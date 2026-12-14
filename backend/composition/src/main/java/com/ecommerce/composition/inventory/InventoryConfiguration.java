package com.ecommerce.composition.inventory;

import com.ecommerce.application.inventory.AdjustStockHandler;
import com.ecommerce.application.inventory.GetStockHandler;
import com.ecommerce.application.inventory.ListStockHandler;
import com.ecommerce.domain.audit.AuditLog;
import com.ecommerce.domain.inventory.StockReader;
import com.ecommerce.domain.inventory.StockRepository;
import com.ecommerce.persistence.inventory.JpaStockReader;
import com.ecommerce.persistence.inventory.JpaStockRepository;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

/** Wires the inventory feature; every bean is declared by its port (ADR 0007). */
@AutoConfiguration
class InventoryConfiguration {

    @Bean
    StockRepository stockRepository(EntityManager entityManager) {
        return new JpaStockRepository(entityManager);
    }

    @Bean
    StockReader stockReader(EntityManager entityManager) {
        return new JpaStockReader(entityManager);
    }

    @Bean
    AdjustStockHandler adjustStockHandler(StockRepository stock, StockReader reader, AuditLog auditLog, Clock clock) {
        return new AdjustStockHandler(stock, reader, auditLog, clock);
    }

    @Bean
    GetStockHandler getStockHandler(StockReader reader) {
        return new GetStockHandler(reader);
    }

    @Bean
    ListStockHandler listStockHandler(StockReader reader) {
        return new ListStockHandler(reader);
    }
}
