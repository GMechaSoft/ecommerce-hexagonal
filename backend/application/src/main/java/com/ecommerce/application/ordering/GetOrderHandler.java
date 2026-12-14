package com.ecommerce.application.ordering;

import com.ecommerce.domain.identity.UserRepository;
import com.ecommerce.domain.ordering.OrderRepository;
import org.springframework.transaction.annotation.Transactional;

public class GetOrderHandler {

    private final OrderRepository orders;
    private final OrderResults results;

    public GetOrderHandler(OrderRepository orders, UserRepository users) {
        this.orders = orders;
        this.results = new OrderResults(users);
    }

    @Transactional(readOnly = true)
    public OrderResult handle(GetOrderQuery query) {
        return orders.findById(query.orderId())
                .filter(order -> query.asAdministrator() || order.customerId().equals(query.requestedBy()))
                .map(results::of)
                .orElseThrow(() -> new OrderNotFoundException(query.orderId()));
    }
}
