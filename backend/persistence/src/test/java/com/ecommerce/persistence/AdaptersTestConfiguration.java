package com.ecommerce.persistence;

import com.ecommerce.domain.audit.AuditLog;
import com.ecommerce.domain.catalog.ProductRepository;
import com.ecommerce.domain.catalog.ProductSearchReader;
import com.ecommerce.domain.identity.UserRepository;
import com.ecommerce.persistence.audit.JpaAuditLog;
import com.ecommerce.persistence.catalog.JpaProductRepository;
import com.ecommerce.persistence.catalog.JpaProductSearchReader;
import com.ecommerce.persistence.identity.JpaUserRepository;
import jakarta.persistence.EntityManager;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * The adapters as Spring beans, wired as {@code composition} wires them, so their transaction
 * annotations apply in the tests.
 */
@TestConfiguration(proxyBeanMethods = false)
public class AdaptersTestConfiguration {

    @Bean
    UserRepository userRepository(EntityManager entityManager) {
        return new JpaUserRepository(entityManager);
    }

    @Bean
    AuditLog auditLog(EntityManager entityManager) {
        return new JpaAuditLog(entityManager);
    }

    @Bean
    ProductRepository productRepository(EntityManager entityManager) {
        return new JpaProductRepository(entityManager);
    }

    @Bean
    ProductSearchReader productSearchReader(EntityManager entityManager) {
        return new JpaProductSearchReader(entityManager);
    }
}
