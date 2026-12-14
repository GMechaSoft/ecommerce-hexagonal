package com.ecommerce.domain.inventory;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.shared.BusinessRuleViolationException;

/** Adding the units would take the stock above {@link StockLevel#MAX_UNITS} (422). */
public class StockLimitExceededException extends BusinessRuleViolationException {

    public StockLimitExceededException(ProductId productId) {
        super("Stock of product " + productId + " would exceed " + StockLevel.MAX_UNITS + " units");
    }
}
