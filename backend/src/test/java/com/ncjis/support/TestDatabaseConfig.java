package com.ncjis.support;

import org.flywaydb.core.Flyway;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Wipes the test schema before applying the migrations.
 *
 * <p>The suite runs against the persistent local PostgreSQL rather than a throw-away
 * database, so without this a run would inherit whatever the previous run left
 * behind and assertions about counts would drift between runs.
 *
 * <p>Cleaning is destructive, so it is guarded twice: the bean is only active under
 * the {@code test} profile, and it refuses to run unless the JDBC connection really
 * points at {@code ncjis_test}.
 */
@Configuration
@Profile("test")
public class TestDatabaseConfig {

    private static final String EXPECTED_DATABASE = "ncjis_test";

    @Bean
    public FlywayMigrationStrategy cleanBeforeMigrate() {
        return flyway -> {
            assertPointedAtTestDatabase(flyway);
            flyway.clean();
            flyway.migrate();
        };
    }

    private void assertPointedAtTestDatabase(Flyway flyway) {
        DataSource dataSource = flyway.getConfiguration().getDataSource();
        String url;
        try (Connection connection = dataSource.getConnection()) {
            url = connection.getMetaData().getURL();
        } catch (SQLException ex) {
            throw new IllegalStateException("Could not inspect the test datasource before cleaning it", ex);
        }

        if (url == null || !url.contains(EXPECTED_DATABASE)) {
            throw new IllegalStateException(
                    "Refusing to clean a database that is not " + EXPECTED_DATABASE
                            + "; the test datasource points at " + url);
        }
    }
}
