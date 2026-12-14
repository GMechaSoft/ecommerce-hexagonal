package com.ecommerce.composition.catalog;

import com.ecommerce.application.catalog.ChangeProductStatusHandler;
import com.ecommerce.application.catalog.CreateProductHandler;
import com.ecommerce.application.catalog.GetProductHandler;
import com.ecommerce.application.catalog.SearchProductsHandler;
import com.ecommerce.application.catalog.UpdateProductHandler;
import com.ecommerce.domain.audit.AuditLog;
import com.ecommerce.domain.catalog.ProductRepository;
import com.ecommerce.domain.catalog.ProductSearchReader;
import com.ecommerce.domain.inventory.StockRepository;
import com.ecommerce.persistence.catalog.JpaProductRepository;
import com.ecommerce.persistence.catalog.JpaProductSearchReader;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

/** Wires the catalog feature; every bean is declared by its port (ADR 0007). */
@AutoConfiguration
class CatalogConfiguration {

    @Bean
    ProductRepository productRepository(EntityManager entityManager) {
        return new JpaProductRepository(entityManager);
    }

    @Bean
    ProductSearchReader productSearchReader(EntityManager entityManager) {
        return new JpaProductSearchReader(entityManager);
    }

    @Bean
    CreateProductHandler createProductHandler(ProductRepository products, StockRepository stock, AuditLog auditLog,
                                              Clock clock) {
        return new CreateProductHandler(products, stock, auditLog, clock);
    }

    @Bean
    UpdateProductHandler updateProductHandler(ProductRepository products, AuditLog auditLog, Clock clock) {
        return new UpdateProductHandler(products, auditLog, clock);
    }

    @Bean
    ChangeProductStatusHandler changeProductStatusHandler(ProductRepository products, AuditLog auditLog, Clock clock) {
        return new ChangeProductStatusHandler(products, auditLog, clock);
    }

    @Bean
    GetProductHandler getProductHandler(ProductRepository products) {
        return new GetProductHandler(products);
    }

    @Bean
    SearchProductsHandler searchProductsHandler(ProductSearchReader reader) {
        return new SearchProductsHandler(reader);
    }
}
