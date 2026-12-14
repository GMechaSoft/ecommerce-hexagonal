package com.ecommerce.domain.ordering;

import com.ecommerce.domain.shared.DomainValidationException;
import com.ecommerce.domain.shared.Percentage;
import com.ecommerce.domain.shared.Preconditions;

/**
 * A rule an order met and the percentage it gave at that moment. Stored with the order, so a
 * later change in the configuration never changes what an old order shows.
 */
public record AppliedDiscount(DiscountRule rule, Percentage percentage) {

    public AppliedDiscount {
        Preconditions.requireValue(rule, "rule");
        Preconditions.requireValue(percentage, "percentage");
        if (percentage.isZero()) {
            throw new DomainValidationException("an applied discount must be greater than zero");
        }
    }
}
