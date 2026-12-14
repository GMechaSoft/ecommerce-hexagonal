package com.ecommerce.persistence.catalog;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;

/** V2's constraints reject what the domain should never produce. Plain SQL on purpose. */
@DataJpaTest
class CatalogSchemaTest {

    @Autowired
    private JdbcClient jdbc;

    @Test
    void rejectsAZeroPrice() {
        assertViolates("ck_product_price_positive", "LAP-1", "Laptop", null, "0");
    }

    // One violation per test: PostgreSQL aborts the test's transaction after the first one.

    @Test
    void rejectsALowerCaseSku() {
        assertViolates("ck_product_sku_format", "lap-1", "Laptop", null, "10");
    }

    @Test
    void rejectsASkuStartingWithAHyphen() {
        assertViolates("ck_product_sku_format", "-LAP", "Laptop", null, "10");
    }

    @Test
    void rejectsABlankName() {
        assertViolates("ck_product_name_not_blank", "LAP-1", " ", null, "10");
    }

    @Test
    void rejectsAnEmptyDescription() {
        assertViolates("ck_product_description_not_blank", "LAP-1", "Laptop", "", "10");
    }

    private void assertViolates(String constraint, String sku, String name, @Nullable String description,
                                String price) {
        assertThatThrownBy(() -> jdbc.sql("""
                        INSERT INTO product (id, sku, name, description, category, price, active, created_at, version)
                        VALUES (:id, :sku, :name, :description, 'Computers', :price, TRUE, :createdAt, 0)
                        """)
                .param("id", UUID.randomUUID())
                .param("sku", sku)
                .param("name", name)
                .param("description", description)
                .param("price", new BigDecimal(price))
                .param("createdAt", Timestamp.from(Instant.now()))
                .update())
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining(constraint);
    }
}
