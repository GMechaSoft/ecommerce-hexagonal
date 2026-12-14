package com.ecommerce.domain.ordering;

import com.ecommerce.domain.shared.BusinessRuleViolationException;

/** A random order was requested, but no active product has stock (422). */
public class NoProductsAvailableException extends BusinessRuleViolationException {

    public NoProductsAvailableException() {
        super("No products are available for a random order");
    }
}
