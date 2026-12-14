package com.ecommerce.domain.inventory;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.catalog.Sku;

/** Read model: the stock of one product, with what identifies the product to a person. */
public record StockSummary(ProductId productId, Sku sku, String name, boolean active, StockLevel stock) {
}
