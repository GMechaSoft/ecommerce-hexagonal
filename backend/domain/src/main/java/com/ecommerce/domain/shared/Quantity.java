package com.ecommerce.domain.shared;

/** A number of units being moved: added to stock, removed from it or ordered. Always positive. */
public record Quantity(int units) {

    public Quantity {
        if (units < 1) {
            throw new DomainValidationException("quantity must be greater than zero");
        }
    }
}
