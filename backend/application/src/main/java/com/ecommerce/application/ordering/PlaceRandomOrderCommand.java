package com.ecommerce.application.ordering;

import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.shared.Preconditions;

/** A customer asks the system to choose the products and quantities of an order. */
public record PlaceRandomOrderCommand(UserId requestedBy) {

    public PlaceRandomOrderCommand {
        Preconditions.requireValue(requestedBy, "requestedBy");
    }
}
