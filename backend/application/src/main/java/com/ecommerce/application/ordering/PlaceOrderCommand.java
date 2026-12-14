package com.ecommerce.application.ordering;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.shared.Preconditions;
import java.util.List;

/** A customer's order with the products and quantities they chose. */
public record PlaceOrderCommand(UserId requestedBy, List<Line> lines) {

    public PlaceOrderCommand {
        Preconditions.requireValue(requestedBy, "requestedBy");
        lines = List.copyOf(Preconditions.requireValue(lines, "lines"));
    }

    public record Line(ProductId productId, int quantity) {

        public Line {
            Preconditions.requireValue(productId, "productId");
        }
    }
}
