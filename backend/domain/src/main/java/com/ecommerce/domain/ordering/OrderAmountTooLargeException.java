package com.ecommerce.domain.ordering;

import com.ecommerce.domain.shared.BusinessRuleViolationException;
import com.ecommerce.domain.shared.Money;

/** The subtotal does not fit in an amount (422). */
public class OrderAmountTooLargeException extends BusinessRuleViolationException {

    public OrderAmountTooLargeException() {
        super("The order subtotal must be at most " + Money.MAX.toPlainString());
    }
}
