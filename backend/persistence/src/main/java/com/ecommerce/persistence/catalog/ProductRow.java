package com.ecommerce.persistence.catalog;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Projection of a {@code product} row: only the columns a search returns, no entity. */
record ProductRow(UUID id, String sku, String name, @Nullable String description, String category,
                  BigDecimal price, boolean active, Instant createdAt) {
}
