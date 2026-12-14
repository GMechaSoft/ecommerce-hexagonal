package com.ecommerce.domain.reporting;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.catalog.Sku;
import com.ecommerce.domain.inventory.StockLevel;
import com.ecommerce.domain.shared.Money;

/** Read model: an active product with its price and current stock. */
public record ActiveProduct(ProductId productId, Sku sku, String name, String category, Money price,
                            StockLevel stock) {
}
