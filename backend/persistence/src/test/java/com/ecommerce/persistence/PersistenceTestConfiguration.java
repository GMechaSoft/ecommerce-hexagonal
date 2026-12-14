package com.ecommerce.persistence;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Configuration that {@code @DataJpaTest} finds by searching up from the test package: this
 * module has no application class. {@code @AutoConfigurationPackage} marks this package as the
 * root that Spring Data scans for entities and repositories, as {@code @SpringBootApplication}
 * would. The database is a PostgreSQL container wired through {@code @ServiceConnection}.
 */
@SpringBootConfiguration(proxyBeanMethods = false)
@AutoConfigurationPackage
public class PersistenceTestConfiguration {

    private static final DockerImageName POSTGRES_IMAGE = DockerImageName.parse("postgres:18-alpine");

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer(POSTGRES_IMAGE);
    }
}
