package com.prayer.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.prayer.demo.prayers.Prayer;
import com.prayer.demo.prayers.PrayerRepo;
import com.prayer.demo.user.User;
import com.prayer.demo.user.UserRepo;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = {
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class FlywayMigrationTest extends AbstractIntegrationTest {
    @Autowired
    private Flyway flyway;

    @Autowired
    private UserRepo userRepo;

    @Autowired
    private PrayerRepo prayerRepo;

    @Test
    void appliesBaselineMigrationAndCreatesSchemaMatchingEntities() {
        assertEquals(1, flyway.info().applied().length);
    }

    @Test
    @Transactional
    void migratedSchemaSupportsGeneratedUserAndPrayerIds() {
        User user = new User();
        user.setUsername("flyway-test-user");
        user.setFirstName("Flyway");
        user.setLastName("Test");
        user.setHashedPassword("not-a-real-password");
        assertNotNull(userRepo.saveAndFlush(user).getId());

        Prayer prayer = new Prayer();
        prayer.setName("Flyway test prayer");
        prayer.setContent("Test content");
        assertTrue(prayerRepo.saveAndFlush(prayer).getNumber() > 0);
    }
}
