package com.prayer.demo;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:praybook-test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwt.secret=dGVzdC1qd3QtaG1hYy1zaGEyNTYta2V5LW11c3QtYmUtMzItYnl0ZXM="
})
@ActiveProfiles("test")
@ContextConfiguration(initializers = AbstractIntegrationTest.TestDatabaseGuard.class)
public abstract class AbstractIntegrationTest {
    public static class TestDatabaseGuard implements ApplicationContextInitializer<ConfigurableApplicationContext> {
        @Override
        public void initialize(ConfigurableApplicationContext applicationContext) {
            Environment environment = applicationContext.getEnvironment();
            String jdbcUrl = environment.getProperty("spring.datasource.url", "");
            if (!jdbcUrl.startsWith("jdbc:h2:mem:praybook-test")) {
                throw new IllegalStateException(
                        "Integration tests must use the isolated in-memory H2 database; refusing JDBC URL");
            }
        }
    }
}
