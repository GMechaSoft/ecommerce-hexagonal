package com.ecommerce.composition.shared;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration;
import org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Points JPA at the persistence module. It must run before Boot's JPA auto-configurations:
 * otherwise they only scan the package of the {@code @SpringBootApplication} class
 * ({@code com.ecommerce.http}) and find no entities or repositories.
 */
@AutoConfiguration(before = {
        HibernateJpaAutoConfiguration.class,
        DataJpaRepositoriesAutoConfiguration.class
})
@EntityScan(basePackages = PersistenceConfiguration.PERSISTENCE_PACKAGE)
@EnableJpaRepositories(basePackages = PersistenceConfiguration.PERSISTENCE_PACKAGE)
class PersistenceConfiguration {

    static final String PERSISTENCE_PACKAGE = "com.ecommerce.persistence";
}
