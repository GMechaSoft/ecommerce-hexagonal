package com.ecommerce.application.ordering;

import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.ordering.OrderId;
import com.ecommerce.domain.shared.Preconditions;

/**
 * @param asAdministrator whether the caller may see every order; everybody else only sees
 *                        their own
 */
public record GetOrderQuery(OrderId orderId, UserId requestedBy, boolean asAdministrator) {

    public GetOrderQuery {
        Preconditions.requireValue(orderId, "orderId");
        Preconditions.requireValue(requestedBy, "requestedBy");
    }
}
