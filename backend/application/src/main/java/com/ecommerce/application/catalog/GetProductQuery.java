package com.ecommerce.application.catalog;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.shared.Preconditions;

/**
 * @param includeInactive whether the caller may see inactive products (administrators); for
 *                        everybody else an inactive product does not exist
 */
public record GetProductQuery(ProductId productId, boolean includeInactive) {

    public GetProductQuery {
        Preconditions.requireValue(productId, "productId");
    }
}
