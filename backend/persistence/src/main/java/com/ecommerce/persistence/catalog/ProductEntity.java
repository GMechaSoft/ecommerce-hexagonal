package com.ecommerce.persistence.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Row of {@code product}. Never leaves this module (ADR 0004). */
@Entity
@Table(name = "product")
class ProductEntity {

    @Id
    UUID id;

    @Column(nullable = false, length = 40)
    String sku;

    @Column(nullable = false, length = 150)
    String name;

    @Column(length = 2000)
    @Nullable String description;

    @Column(nullable = false, length = 60)
    String category;

    @Column(nullable = false, precision = 12, scale = 2)
    BigDecimal price;

    @Column(nullable = false)
    boolean active;

    @Column(name = "created_at", nullable = false)
    Instant createdAt;

    @Version
    @Column(nullable = false)
    long version;

    protected ProductEntity() {
    }
}
