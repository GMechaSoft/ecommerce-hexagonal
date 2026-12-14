package com.ecommerce.application.inventory;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.shared.Preconditions;

public record GetStockQuery(ProductId productId) {

    public GetStockQuery {
        Preconditions.requireValue(productId, "productId");
    }
}
