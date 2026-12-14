package com.ecommerce.application.ordering;

import com.ecommerce.application.shared.NotFoundException;
import com.ecommerce.domain.ordering.OrderId;

/** Also raised for another customer's order: its existence is not revealed (404, not 403). */
public class OrderNotFoundException extends NotFoundException {

    public OrderNotFoundException(OrderId id) {
        super("Order " + id + " not found");
    }
}
