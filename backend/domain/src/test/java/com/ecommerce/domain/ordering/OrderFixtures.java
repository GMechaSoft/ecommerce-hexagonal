package com.ecommerce.domain.ordering;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.shared.Money;
import com.ecommerce.domain.shared.Quantity;

final class OrderFixtures {

    private OrderFixtures() {
    }

    static OrderLine line(int quantity, String unitPrice) {
        return new OrderLine(ProductId.newId(), new Quantity(quantity), Money.of(unitPrice));
    }
}
