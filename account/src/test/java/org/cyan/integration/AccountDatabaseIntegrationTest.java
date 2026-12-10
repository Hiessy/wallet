package org.cyan.integration;

import org.cyan.core.data.AccountRepository;
import org.cyan.core.data.model.Account;
import org.junit.jupiter.api.AfterEach;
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

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Starts the whole account service against a real Postgres with ddl-auto=validate,
 * so the schema must come from the Liquibase migrations, not from Hibernate.
 */
@SpringBootTest
@Testcontainers
class AccountDatabaseIntegrationTest {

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

    @AfterEach
    void tearDown() {
        accountRepository.deleteAll();
    }

    @Test
    void savesAndReadsAnAccountWithTheExactBalance() {
        accountRepository.save(Account.builder()
                .alias("JohnDoe123")
                .bankName("Default Bank")
                .balance(new BigDecimal("10.50"))
                .build());

        Account found = accountRepository.findByAlias("JohnDoe123").orElseThrow();

        assertNotNull(found.getId());
        assertEquals(0, new BigDecimal("10.50").compareTo(found.getBalance()));
        assertNotNull(found.getCreatedAt());
        assertEquals(0L, found.getVersion());
    }
}
