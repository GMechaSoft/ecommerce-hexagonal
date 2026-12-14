package com.ecommerce.persistence.ordering;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.math.BigDecimal;
import java.util.UUID;

/** Row of {@code order_line}; its position is the {@code line_no} column. */
@Embeddable
class OrderLineEmbeddable {

    @Column(name = "product_id", nullable = false)
    UUID productId;

    @Column(nullable = false, length = 40)
    String sku;

    @Column(name = "product_name", nullable = false, length = 150)
    String productName;

    @Column(nullable = false)
    int quantity;

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    BigDecimal unitPrice;

    protected OrderLineEmbeddable() {
    }

    OrderLineEmbeddable(UUID productId, String sku, String productName, int quantity, BigDecimal unitPrice) {
        this.productId = productId;
        this.sku = sku;
        this.productName = productName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }
}
