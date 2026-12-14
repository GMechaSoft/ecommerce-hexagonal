package com.ecommerce.persistence.ordering;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * V4's constraints reject what the domain should never produce. Plain SQL on purpose. One
 * violation per test: PostgreSQL aborts the test's transaction after the first one.
 */
@DataJpaTest
class OrderingSchemaTest {

    private static final Timestamp NOW = Timestamp.from(Instant.parse("2026-12-14T10:00:00Z"));

    @Autowired
    private JdbcClient jdbc;

    private UUID customerId;
    private UUID productId;

    @BeforeEach
    void insertACustomerAndAProduct() {
        customerId = UUID.randomUUID();
        productId = UUID.randomUUID();
        jdbc.sql("""
                        INSERT INTO app_user (id, email, full_name, password_hash, role, enabled, created_at, version)
                        VALUES (:id, :email, 'Customer', '{bcrypt}x', 'CUSTOMER', TRUE, :now, 0)
                        """)
                .param("id", customerId).param("email", customerId + "@example.com").param("now", NOW).update();
        jdbc.sql("""
                        INSERT INTO product (id, sku, name, category, price, active, created_at, version)
                        VALUES (:id, :sku, 'Laptop', 'Computers', 10, TRUE, :now, 0)
                        """)
                .param("id", productId).param("sku", "S-" + productId.toString().substring(0, 8).toUpperCase())
                .param("now", NOW).update();
    }

    @Test
    void rejectsATotalThatIsNotTheSubtotalMinusTheDiscount() {
        assertViolates("ck_customer_order_total", () -> order("100.00", 10, "10.00", "95.00"));
    }

    @Test
    void rejectsADiscountLargerThanTheSubtotal() {
        assertViolates("ck_customer_order_discount_amount_range", () -> order("10.00", 100, "11.00", "-1.00"));
    }

    @Test
    void rejectsADiscountPercentageAboveOneHundred() {
        assertViolates("ck_customer_order_discount_percentage_range", () -> order("10.00", 101, "0.00", "10.00"));
    }

    @Test
    void rejectsAZeroQuantity() {
        var orderId = order("10.00", 0, "0.00", "10.00");
        assertViolates("ck_order_line_quantity_range", () -> line(orderId, 0, 0));
    }

    @Test
    void rejectsALineSkuThatTheCatalogWouldReject() {
        var orderId = order("10.00", 0, "0.00", "10.00");
        assertViolates("ck_order_line_sku_format", () -> line(orderId, 0, 1, "lap 1", "Laptop"));
    }

    @Test
    void rejectsABlankProductNameInALine() {
        var orderId = order("10.00", 0, "0.00", "10.00");
        assertViolates("ck_order_line_product_name_not_blank", () -> line(orderId, 0, 1, "LAP-1", "  "));
    }

    @Test
    void rejectsTheSameProductTwiceInAnOrder() {
        var orderId = order("10.00", 0, "0.00", "10.00");
        line(orderId, 0, 1);
        assertViolates("uq_order_line_product", () -> line(orderId, 1, 1));
    }

    @Test
    void rejectsAZeroPercentDiscount() {
        var orderId = order("10.00", 0, "0.00", "10.00");
        assertViolates("ck_order_discount_percentage_range", () -> jdbc.sql("""
                        INSERT INTO order_discount (order_id, rule, percentage) VALUES (:orderId, 'RANDOM_ORDER', 0)
                        """)
                .param("orderId", orderId).update());
    }

    private UUID order(String subtotal, int discountPercentage, String discountAmount, String total) {
        var id = UUID.randomUUID();
        jdbc.sql("""
                        INSERT INTO customer_order (id, customer_id, placed_at, origin, subtotal, discount_percentage,
                                                    discount_amount, total)
                        VALUES (:id, :customerId, :now, 'MANUAL', :subtotal, :percentage, :discountAmount, :total)
                        """)
                .param("id", id).param("customerId", customerId).param("now", NOW)
                .param("subtotal", new BigDecimal(subtotal)).param("percentage", discountPercentage)
                .param("discountAmount", new BigDecimal(discountAmount)).param("total", new BigDecimal(total))
                .update();
        return id;
    }

    private void line(UUID orderId, int lineNo, int quantity) {
        line(orderId, lineNo, quantity, "LAP-1", "Laptop");
    }

    private void line(UUID orderId, int lineNo, int quantity, String sku, String productName) {
        jdbc.sql("""
                        INSERT INTO order_line (order_id, line_no, product_id, sku, product_name, quantity, unit_price)
                        VALUES (:orderId, :lineNo, :productId, :sku, :productName, :quantity, 10)
                        """)
                .param("orderId", orderId).param("lineNo", lineNo).param("productId", productId)
                .param("sku", sku).param("productName", productName).param("quantity", quantity).update();
    }

    private static void assertViolates(String constraint, Runnable insert) {
        assertThatThrownBy(insert::run).isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining(constraint);
    }
}
