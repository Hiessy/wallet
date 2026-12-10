package org.cyan.integration;

import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.cyan.core.data.AccountRepository;
import org.cyan.core.data.model.Account;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.ConfluentKafkaContainer;
import org.testcontainers.utility.DockerImageName;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Contract test: puts on the topic exactly what the alias service sends and checks that the
 * account service turns it into an account. The alias service's JsonSerializer writes the
 * fields of its AliasRegisteredEvent ({@code name}, {@code id}) and adds that class's name
 * in the {@code __TypeId__} header.
 */
@SpringBootTest
@Testcontainers
class AliasCreatedEventIntegrationTest {

    private static final String ALIAS_SERVICE_JSON = "{\"name\":\"JohnDoe123\",\"id\":1}";
    private static final String ALIAS_SERVICE_TYPE = "org.cyan.core.event.model.AliasRegisteredEvent";

    @Container
    private static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:17")
                    .withDatabaseName("banking")
                    .withUsername("postgres")
                    .withPassword("password");

    @Container
    private static final ConfluentKafkaContainer kafka =
            new ConfluentKafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:8.4.1"));

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
    }

    @Autowired
    private AccountRepository accountRepository;

    @Test
    void createsAnAccountFromTheEventTheAliasServiceSends() throws Exception {
        ProducerRecord<String, String> record =
                new ProducerRecord<>("alias-created-topic", ALIAS_SERVICE_JSON);
        record.headers().add("__TypeId__", ALIAS_SERVICE_TYPE.getBytes(StandardCharsets.UTF_8));

        try (KafkaProducer<String, String> producer = new KafkaProducer<>(
                Map.of(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers()),
                new StringSerializer(), new StringSerializer())) {
            producer.send(record).get(10, TimeUnit.SECONDS);
        }

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
                assertTrue(accountRepository.findByAlias("JohnDoe123").isPresent(),
                        "no account was created for alias JohnDoe123"));

        Account account = accountRepository.findByAlias("JohnDoe123").orElseThrow();
        assertTrue(account.getBalance().signum() == 0, "a new account starts at zero");
    }
}
