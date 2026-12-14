package com.ecommerce.application.inventory;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.inventory.StockSummary;

/** The stock of a product as handlers return it. */
public record StockResult(ProductId productId, String sku, String name, boolean active, int stock) {

    public static StockResult from(StockSummary summary) {
        return new StockResult(summary.productId(), summary.sku().value(), summary.name(), summary.active(),
                summary.stock().units());
    }
}
