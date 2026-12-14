package com.ecommerce.application.catalog;

import com.ecommerce.domain.catalog.Product;
import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.catalog.ProductSummary;
import java.math.BigDecimal;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

/** A product as handlers return it. The price is a plain number with two decimals. */
public record ProductResult(ProductId id, String sku, String name, @Nullable String description, String category,
                            BigDecimal price, boolean active, Instant createdAt) {

    public static ProductResult from(Product product) {
        return new ProductResult(product.id(), product.sku().value(), product.name(), product.description(),
                product.category(), product.price().amount(), product.isActive(), product.createdAt());
    }

    public static ProductResult from(ProductSummary summary) {
        return new ProductResult(summary.id(), summary.sku().value(), summary.name(), summary.description(),
                summary.category(), summary.price().amount(), summary.active(), summary.createdAt());
    }
}
