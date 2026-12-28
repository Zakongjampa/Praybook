package com.prayer.demo.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.sql.DriverManager;
import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class FailedPrayerMigrationRecoveryTest {
    @Test
    void repairsOnlyTheFailedV7RecordAndCompletesMigrations() throws Exception {
        String url = "jdbc:h2:mem:recovery-" + UUID.randomUUID()
                + ";MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE";
        Flyway throughV6 = Flyway.configure()
                .dataSource(url, "sa", "")
                .locations("classpath:db/migration")
                .target("6")
                .load();
        throughV6.migrate();

        try (var connection = DriverManager.getConnection(url, "sa", "");
                var statement = connection.createStatement()) {
            statement.executeUpdate("""
                    INSERT INTO "flyway_schema_history"
                        ("installed_rank", "version", "description", "type", "script",
                         "installed_by", "execution_time", "success")
                    VALUES
                        (7, '7', 'generate prayer numbers', 'SQL',
                         'V7__generate_prayer_numbers.sql', 'test', 0, FALSE)
                    """);
        }

        Flyway flyway = Flyway.configure()
                .dataSource(url, "sa", "")
                .locations("classpath:db/migration")
                .load();
        new FailedPrayerMigrationRecovery().flywayMigrationStrategy().migrate(flyway);
        assertEquals("8", flyway.info().current().getVersion().getVersion());

        try (var connection = DriverManager.getConnection(url, "sa", "");
                var statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO prayer (name, content) VALUES ('recovered', 'text')");
        }
    }
}
