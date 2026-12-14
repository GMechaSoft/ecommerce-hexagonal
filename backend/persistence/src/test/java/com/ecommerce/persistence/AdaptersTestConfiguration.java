package com.ecommerce.persistence;

import com.ecommerce.domain.audit.AuditLog;
import com.ecommerce.domain.audit.AuditTrailReader;
import com.ecommerce.domain.catalog.ProductRepository;
import com.ecommerce.domain.catalog.ProductSearchReader;
import com.ecommerce.domain.identity.UserRepository;
import com.ecommerce.domain.inventory.StockReader;
import com.ecommerce.domain.inventory.StockRepository;
import com.ecommerce.domain.ordering.OrderRepository;
import com.ecommerce.domain.ordering.OrderableProductReader;
import com.ecommerce.domain.reporting.SalesReportReader;
import com.ecommerce.persistence.audit.JpaAuditLog;
import com.ecommerce.persistence.audit.JpaAuditTrailReader;
import com.ecommerce.persistence.catalog.JpaProductRepository;
import com.ecommerce.persistence.catalog.JpaProductSearchReader;
import com.ecommerce.persistence.identity.JpaUserRepository;
import com.ecommerce.persistence.inventory.JpaStockReader;
import com.ecommerce.persistence.inventory.JpaStockRepository;
import com.ecommerce.persistence.ordering.JpaOrderRepository;
import com.ecommerce.persistence.ordering.JpaOrderableProductReader;
import com.ecommerce.persistence.reporting.JpaSalesReportReader;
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

    @Bean
    StockRepository stockRepository(EntityManager entityManager) {
        return new JpaStockRepository(entityManager);
    }

    @Bean
    StockReader stockReader(EntityManager entityManager) {
        return new JpaStockReader(entityManager);
    }

    @Bean
    OrderRepository orderRepository(EntityManager entityManager) {
        return new JpaOrderRepository(entityManager);
    }

    @Bean
    OrderableProductReader orderableProductReader(EntityManager entityManager) {
        return new JpaOrderableProductReader(entityManager);
    }

    @Bean
    SalesReportReader salesReportReader(EntityManager entityManager) {
        return new JpaSalesReportReader(entityManager);
    }

    @Bean
    AuditTrailReader auditTrailReader(EntityManager entityManager) {
        return new JpaAuditTrailReader(entityManager);
    }
}
