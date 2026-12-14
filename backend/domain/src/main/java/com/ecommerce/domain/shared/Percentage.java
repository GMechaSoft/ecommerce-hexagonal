package com.ecommerce.domain.shared;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** A whole percentage between 0 and 100, such as a discount. */
public record Percentage(int value) {

    public static final int MAX = 100;

    public Percentage {
        if (value < 0 || value > MAX) {
            throw new DomainValidationException("percentage must be between 0 and " + MAX);
        }
    }

    /** Fails when the sum goes over 100 %. */
    public Percentage plus(Percentage other) {
        return new Percentage(value + other.value);
    }

    public boolean isZero() {
        return value == 0;
    }

    /** This share of the amount, rounded half up to cents, as a receipt would. */
    public Money of(Money amount) {
        return new Money(amount.amount()
                .multiply(BigDecimal.valueOf(value))
                .divide(BigDecimal.valueOf(MAX), Money.SCALE, RoundingMode.HALF_UP));
    }
}
