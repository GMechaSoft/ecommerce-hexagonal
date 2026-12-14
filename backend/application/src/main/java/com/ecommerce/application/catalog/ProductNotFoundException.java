package com.ecommerce.application.catalog;

import com.ecommerce.application.shared.NotFoundException;
import com.ecommerce.domain.catalog.ProductId;

public class ProductNotFoundException extends NotFoundException {

    public ProductNotFoundException(ProductId id) {
        super("Product " + id + " not found");
    }
}
