package com.ecommerce.application.inventory;

import com.ecommerce.application.shared.NotFoundException;
import com.ecommerce.domain.catalog.ProductId;

/** Every product has stock from the moment it is created, so this means an unknown product. */
public class StockNotFoundException extends NotFoundException {

    public StockNotFoundException(ProductId id) {
        super("Product " + id + " not found");
    }
}
