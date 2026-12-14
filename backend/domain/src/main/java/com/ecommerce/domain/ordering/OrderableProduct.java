package com.ecommerce.domain.ordering;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.inventory.StockLevel;

/** An active product with stock, as a candidate for a random order. */
public record OrderableProduct(ProductId productId, StockLevel stock) {
}
