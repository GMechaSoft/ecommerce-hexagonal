package com.ecommerce.domain.ordering;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.shared.BusinessRuleViolationException;

/**
 * An order names a product that does not exist or is inactive (422): the order is what is
 * wrong, not the URL, so it is not a 404.
 */
public class ProductNotAvailableException extends BusinessRuleViolationException {

    public ProductNotAvailableException(ProductId productId) {
        super("Product " + productId + " is not available");
    }
}
