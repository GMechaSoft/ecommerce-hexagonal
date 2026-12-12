package com.ecommerce.http;

import org.springframework.boot.SpringApplication;

/**
 * Runs the application locally against a PostgreSQL started by Testcontainers.
 */
class TestEcommerceApplication {

    public static void main(String[] args) {
        SpringApplication.from(EcommerceApplication::main)
                .with(TestcontainersConfiguration.class)
                .run(args);
    }
}
