package com.ecommerce.application.ordering;

import com.ecommerce.domain.ordering.OrderRepository;
import org.springframework.transaction.annotation.Transactional;

public class GetOrderHandler {

    private final OrderRepository orders;

    public GetOrderHandler(OrderRepository orders) {
        this.orders = orders;
    }

    @Transactional(readOnly = true)
    public OrderResult handle(GetOrderQuery query) {
        return orders.findById(query.orderId())
                .filter(order -> query.asAdministrator() || order.customerId().equals(query.requestedBy()))
                .map(OrderResult::from)
                .orElseThrow(() -> new OrderNotFoundException(query.orderId()));
    }
}
