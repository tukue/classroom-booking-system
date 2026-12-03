package com.classroombooking.infrastructure.database;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DatabaseConfigTest {
    @Test
    void neonJdbcUrlOverridesLocalSettingsAndKeepsSeparateCredentials() {
        String neonUrl = "jdbc:postgresql://ep-training.example.invalid:5432/neondb"
                + "?sslmode=verify-full&sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory";
        DatabaseConfig config = DatabaseConfig.fromEnvironment(Map.of(
                "JDBC_URL", neonUrl,
                "POSTGRES_HOST", "localhost",
                "POSTGRES_PORT", "5433",
                "POSTGRES_DB", "classroom_booking",
                "POSTGRES_USER", "training_user",
                "POSTGRES_PASSWORD", "test-only-password"));
        assertEquals(neonUrl, config.jdbcUrl());
        assertEquals("training_user", config.username());
        assertEquals("test-only-password", config.password());
    }

    @Test
    void usesConnectionDefaultsWhenPasswordIsExplicitlyProvided() {
        DatabaseConfig config = DatabaseConfig.fromEnvironment(
                Map.of("POSTGRES_PASSWORD", "supplied-test-password"));

        assertEquals("jdbc:postgresql://localhost:5433/classroom_booking", config.jdbcUrl());
        assertEquals("classroom_app", config.username());
        assertEquals("supplied-test-password", config.password());
    }

    @Test
    void requiresAnExplicitNonBlankPassword() {
        assertThrows(IllegalStateException.class,
                () -> DatabaseConfig.fromEnvironment(Map.of()));
        assertThrows(IllegalStateException.class,
                () -> DatabaseConfig.fromEnvironment(Map.of("POSTGRES_PASSWORD", " ")));
    }

    @Test
    void buildsUrlAndCredentialsFromEnvironment() {
        DatabaseConfig config = DatabaseConfig.fromEnvironment(Map.of(
                "POSTGRES_HOST", "db.example.test",
                "POSTGRES_PORT", "5440",
                "POSTGRES_DB", "training_rooms",
                "POSTGRES_USER", "booking_service",
                "POSTGRES_PASSWORD", "test-password"));

        assertEquals("jdbc:postgresql://db.example.test:5440/training_rooms", config.jdbcUrl());
        assertEquals("booking_service", config.username());
        assertEquals("test-password", config.password());
    }

    @Test
    void allowsExplicitJdbcUrlOverride() {
        DatabaseConfig config = DatabaseConfig.fromEnvironment(Map.of(
                "JDBC_URL", "jdbc:postgresql://custom-host:6000/custom_db",
                "POSTGRES_PASSWORD", "supplied-test-password"));

        assertEquals("jdbc:postgresql://custom-host:6000/custom_db", config.jdbcUrl());
    }
}
