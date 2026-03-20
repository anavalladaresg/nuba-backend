package com.nuba.nuba_backend;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration test that verifies the DataSource bean is correctly configured
 * and that a live JDBC connection to Supabase Postgres can be established.
 *
 * Prerequisites: the environment variables DB_URL, DB_USERNAME and DB_PASSWORD
 * must be set (or the 'local' profile defaults must be filled in) before running
 * this test.
 *
 * This test is intentionally kept simple — it only asserts that:
 *   1. Spring can build the full application context (including datasource + Flyway).
 *   2. A JDBC connection can be opened and is valid within 2 seconds.
 *
 * Tip for CI/CD: guard this test behind a Maven profile (e.g. -P integration)
 * so that unit tests can run without a live database.
 */
@SpringBootTest
@ActiveProfiles("local")
class DatabaseConnectionTest {

    @Autowired
    private DataSource dataSource;

    @Test
    @DisplayName("DataSource bean is present and JDBC connection is valid")
    void givenSupabaseCredentials_whenOpeningConnection_thenConnectionIsValid()
            throws SQLException {

        assertThat(dataSource)
                .as("DataSource bean must be wired by Spring")
                .isNotNull();

        try (Connection connection = dataSource.getConnection()) {
            boolean valid = connection.isValid(2); // 2-second timeout
            assertThat(valid)
                    .as("JDBC connection to Supabase must be valid")
                    .isTrue();
        }
    }
}
