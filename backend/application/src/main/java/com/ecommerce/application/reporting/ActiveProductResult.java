package com.ecommerce.application.reporting;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.reporting.ActiveProduct;
import java.math.BigDecimal;

public record ActiveProductResult(ProductId productId, String sku, String name, String category, BigDecimal price,
                                  int stock) {

    static ActiveProductResult from(ActiveProduct product) {
        return new ActiveProductResult(product.productId(), product.sku().value(), product.name(), product.category(),
                product.price().amount(), product.stock().units());
    }
}
