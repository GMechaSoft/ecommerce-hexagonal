package com.ecommerce.composition.reporting;

import com.ecommerce.application.reporting.ActiveProductsReportHandler;
import com.ecommerce.application.reporting.TopCustomersHandler;
import com.ecommerce.application.reporting.TopSellingProductsHandler;
import com.ecommerce.domain.reporting.SalesReportReader;
import com.ecommerce.persistence.reporting.JpaSalesReportReader;
import jakarta.persistence.EntityManager;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

/** Wires the reporting feature; every bean is declared by its port (ADR 0007). */
@AutoConfiguration
class ReportingConfiguration {

    @Bean
    SalesReportReader salesReportReader(EntityManager entityManager) {
        return new JpaSalesReportReader(entityManager);
    }

    @Bean
    ActiveProductsReportHandler activeProductsReportHandler(SalesReportReader reader) {
        return new ActiveProductsReportHandler(reader);
    }

    @Bean
    TopSellingProductsHandler topSellingProductsHandler(SalesReportReader reader) {
        return new TopSellingProductsHandler(reader);
    }

    @Bean
    TopCustomersHandler topCustomersHandler(SalesReportReader reader) {
        return new TopCustomersHandler(reader);
    }
}
