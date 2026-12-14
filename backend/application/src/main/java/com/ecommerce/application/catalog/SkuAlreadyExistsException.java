package com.ecommerce.application.catalog;

import com.ecommerce.application.shared.ConflictException;
import com.ecommerce.domain.catalog.Sku;

public class SkuAlreadyExistsException extends ConflictException {

    public SkuAlreadyExistsException(Sku sku) {
        super("A product with SKU " + sku + " already exists");
    }
}
