package com.ecommerce.domain.inventory;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.shared.BusinessRuleViolationException;

/** There are fewer units than requested (422). */
public class InsufficientStockException extends BusinessRuleViolationException {

    public InsufficientStockException(ProductId productId) {
        super("Insufficient stock for product " + productId);
    }
}
