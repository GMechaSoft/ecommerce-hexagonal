package com.ecommerce.domain.catalog;

import com.ecommerce.domain.shared.Money;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

/** Read model of a product found by a search (ADR 0005): data only, no behavior. */
public record ProductSummary(ProductId id, Sku sku, String name, @Nullable String description, String category,
                             Money price, boolean active, Instant createdAt) {
}
