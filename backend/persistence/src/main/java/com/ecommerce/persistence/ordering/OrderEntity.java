package com.ecommerce.persistence.ordering;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.Immutable;

/**
 * Row of {@code customer_order} with its lines and discounts. Orders are only inserted, so it
 * is immutable and has no {@code @Version} (ADR 0004). Never leaves this module.
 */
@Entity
@Immutable
@Table(name = "customer_order")
class OrderEntity {

    /** Loads the collections of a whole page of orders in one query each, not one per order. */
    private static final int BATCH = 100;

    @Id
    UUID id;

    @Column(name = "customer_id", nullable = false)
    UUID customerId;

    @Column(name = "placed_at", nullable = false)
    Instant placedAt;

    @Column(nullable = false, length = 20)
    String origin;

    @Column(nullable = false, precision = 12, scale = 2)
    BigDecimal subtotal;

    @Column(name = "discount_percentage", nullable = false)
    int discountPercentage;

    @Column(name = "discount_amount", nullable = false, precision = 12, scale = 2)
    BigDecimal discountAmount;

    @Column(nullable = false, precision = 12, scale = 2)
    BigDecimal total;

    @ElementCollection
    @CollectionTable(name = "order_line", joinColumns = @JoinColumn(name = "order_id"))
    @OrderColumn(name = "line_no")
    @BatchSize(size = BATCH)
    List<OrderLineEmbeddable> lines = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "order_discount", joinColumns = @JoinColumn(name = "order_id"))
    @BatchSize(size = BATCH)
    List<OrderDiscountEmbeddable> discounts = new ArrayList<>();

    protected OrderEntity() {
    }
}
