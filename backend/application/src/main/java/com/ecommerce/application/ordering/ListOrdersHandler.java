package com.ecommerce.application.ordering;

import com.ecommerce.domain.identity.UserRepository;
import com.ecommerce.domain.ordering.OrderRepository;
import com.ecommerce.domain.shared.Page;
import org.springframework.transaction.annotation.Transactional;

public class ListOrdersHandler {

    private final OrderRepository orders;
    private final OrderResults results;

    public ListOrdersHandler(OrderRepository orders, UserRepository users) {
        this.orders = orders;
        this.results = new OrderResults(users);
    }

    /** Most recent first. */
    @Transactional(readOnly = true)
    public Page<OrderResult> handle(ListOrdersQuery query) {
        var page = query.asAdministrator()
                ? orders.findAll(query.pageRequest())
                : orders.findByCustomer(query.requestedBy(), query.pageRequest());
        return results.of(page);
    }
}
