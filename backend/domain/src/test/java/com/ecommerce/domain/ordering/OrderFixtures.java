package com.ecommerce.domain.ordering;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.catalog.Sku;
import com.ecommerce.domain.shared.Money;
import com.ecommerce.domain.shared.Quantity;

final class OrderFixtures {

    private OrderFixtures() {
    }

    static OrderLine line(int quantity, String unitPrice) {
        return line(ProductId.newId(), quantity, unitPrice);
    }

    static OrderLine line(ProductId productId, int quantity, String unitPrice) {
        return new OrderLine(productId, new Sku("SKU-1"), "Product", new Quantity(quantity), Money.of(unitPrice));
    }
}
