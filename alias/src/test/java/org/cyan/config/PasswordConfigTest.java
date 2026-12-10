package org.cyan.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordConfigTest {

    private final PasswordEncoder encoder = new PasswordConfig().passwordEncoder();

    @Test
    void hashIsBcryptAndDoesNotContainThePassword() {
        String hash = encoder.encode("s3cret");

        assertTrue(hash.startsWith("$2a$"), "expected a BCrypt hash, got " + hash);
        assertFalse(hash.contains("s3cret"));
    }

    @Test
    void samePasswordGivesDifferentHashesBecauseOfTheSalt() {
        assertNotEquals(encoder.encode("s3cret"), encoder.encode("s3cret"));
    }

    @Test
    void matchesOnlyTheOriginalPassword() {
        String hash = encoder.encode("s3cret");

        assertTrue(encoder.matches("s3cret", hash));
        assertFalse(encoder.matches("wrong", hash));
    }
}
