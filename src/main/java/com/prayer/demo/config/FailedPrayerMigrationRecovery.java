package com.prayer.demo.config;

import java.util.Arrays;

import org.flywaydb.core.api.MigrationInfo;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("prod")
public class FailedPrayerMigrationRecovery {
    @Bean
    FlywayMigrationStrategy flywayMigrationStrategy() {
        return flyway -> {
            MigrationInfo[] failed = Arrays.stream(flyway.info().all())
                    .filter(info -> info.getState().isFailed())
                    .toArray(MigrationInfo[]::new);
            if (failed.length == 1
                    && failed[0].getVersion() != null
                    && "7".equals(failed[0].getVersion().getVersion())
                    && "V7__generate_prayer_numbers.sql".equals(failed[0].getScript())) {
                // The original V7 had one ALTER statement. MySQL rejected it
                // before changing prayer.number, leaving only this failed record.
                flyway.repair();
            }
            flyway.migrate();
        };
    }
}
