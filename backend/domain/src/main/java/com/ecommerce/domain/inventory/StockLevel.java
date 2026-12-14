package com.ecommerce.domain.inventory;

import com.ecommerce.domain.shared.DomainValidationException;

/**
 * Units available of a product. Zero means sold out; it is never negative and never above
 * {@link #MAX_UNITS}.
 */
public record StockLevel(int units) {

    /**
     * Upper bound of the stock of one product, well below the integer limit so that adding to it
     * can never overflow. The migration's {@code CHECK} repeats it.
     */
    public static final int MAX_UNITS = 1_000_000_000;

    public StockLevel {
        if (units < 0) {
            throw new DomainValidationException("stock must be zero or greater");
        }
        if (units > MAX_UNITS) {
            throw new DomainValidationException("stock must not exceed " + MAX_UNITS);
        }
    }
}
