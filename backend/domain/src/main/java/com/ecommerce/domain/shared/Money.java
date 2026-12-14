package com.ecommerce.domain.shared;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * An amount in the store's single currency, with two decimals. Values with more decimals are
 * rejected rather than rounded: rounding a price silently would change what the user typed.
 * The upper bound matches {@code NUMERIC(12, 2)}.
 */
public record Money(BigDecimal amount) implements Comparable<Money> {

    public static final int SCALE = 2;
    public static final BigDecimal MAX = new BigDecimal("9999999999.99");

    public Money {
        Preconditions.requireValue(amount, "amount");
        if (amount.stripTrailingZeros().scale() > SCALE) {
            throw new DomainValidationException("amount must have at most " + SCALE + " decimals");
        }
        if (amount.signum() < 0) {
            throw new DomainValidationException("amount must not be negative");
        }
        if (amount.compareTo(MAX) > 0) {
            throw new DomainValidationException("amount must be at most " + MAX.toPlainString());
        }
        amount = amount.setScale(SCALE, RoundingMode.UNNECESSARY);
    }

    public static Money of(String amount) {
        try {
            return new Money(new BigDecimal(amount));
        } catch (NumberFormatException e) {
            throw new DomainValidationException("amount is not a number");
        }
    }

    public boolean isPositive() {
        return amount.signum() > 0;
    }

    @Override
    public int compareTo(Money other) {
        return amount.compareTo(other.amount);
    }

    @Override
    public String toString() {
        return amount.toPlainString();
    }
}
