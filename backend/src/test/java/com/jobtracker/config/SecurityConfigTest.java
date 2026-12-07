package com.jobtracker.config;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

/** Plain unit tests (no Spring context) for the JWT secret safety checks. */
class SecurityConfigTest {

    private final SecurityConfig config = new SecurityConfig();

    @Test
    void devSecretIsAllowedWithInMemoryDatabase() {
        assertThatCode(() -> config.jwtKey(SecurityConfig.DEV_SECRET, "jdbc:h2:mem:jobtracker"))
                .doesNotThrowAnyException();
    }

    @Test
    void devSecretIsRejectedWithPostgres() {
        assertThatThrownBy(() -> config.jwtKey(SecurityConfig.DEV_SECRET, "jdbc:postgresql://host/db"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
    }

    @Test
    void shortSecretIsRejected() {
        assertThatThrownBy(() -> config.jwtKey("too-short", "jdbc:h2:mem:jobtracker"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("at least 32");
    }
}
