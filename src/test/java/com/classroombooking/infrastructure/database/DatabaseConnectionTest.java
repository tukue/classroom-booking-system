package com.classroombooking.infrastructure.database;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Opt-in smoke test for the configured database; does not initialize schema or modify data. */
@EnabledIfSystemProperty(named = "db.connection", matches = "true")
class DatabaseConnectionTest {
    @Test
    void connectsThroughApplicationFactoryAndExecutesReadOnlyQuery() throws Exception {
        var database = new DatabaseManager(DatabaseConfig.fromEnvironment());
        try (var connection = database.openConnection()) {
            connection.setReadOnly(true);
            connection.setAutoCommit(false);
            try {
                try (var statement = connection.createStatement()) {
                    statement.setQueryTimeout(15);
                    // Enforce server-side read-only mode independently of JDBC driver hints.
                    statement.execute("SET TRANSACTION READ ONLY");
                    try (var result = statement.executeQuery(
                            "SELECT 1, current_database(), current_user, current_setting('transaction_read_only')")) {
                        assertTrue(result.next());
                        assertEquals(1, result.getInt(1));
                        assertFalse(result.getString(2).isBlank());
                        assertFalse(result.getString(3).isBlank());
                        assertEquals("on", result.getString(4));
                        assertFalse(result.next());
                    }
                }
            } finally {
                connection.rollback();
            }
        }
    }
}
