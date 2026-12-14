package com.ecommerce.application.catalog;

import com.ecommerce.domain.catalog.ProductRepository;
import org.springframework.transaction.annotation.Transactional;

public class GetProductHandler {

    private final ProductRepository products;

    public GetProductHandler(ProductRepository products) {
        this.products = products;
    }

    /** An inactive product is a 404 for callers who may not see it, not a 403: it is hidden. */
    @Transactional(readOnly = true)
    public ProductResult handle(GetProductQuery query) {
        return products.findById(query.productId())
                .filter(product -> query.includeInactive() || product.isActive())
                .map(ProductResult::from)
                .orElseThrow(() -> new ProductNotFoundException(query.productId()));
    }
}
