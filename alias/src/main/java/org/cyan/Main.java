package org.cyan;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.TimeZone;

@SpringBootApplication
public class Main {
    public static void main(String[] args) {
        // Windows maps Argentina to the old alias America/Buenos_Aires, which Postgres 17
        // rejects when the JDBC driver connects. Run in UTC; it is the right default for money anyway.
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        SpringApplication.run(Main.class, args);
    }
}