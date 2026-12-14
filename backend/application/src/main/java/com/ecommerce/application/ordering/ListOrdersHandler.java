package com.ecommerce.application.ordering;

import com.ecommerce.domain.ordering.OrderRepository;
import com.ecommerce.domain.shared.Page;
import org.springframework.transaction.annotation.Transactional;

public class ListOrdersHandler {

    private final OrderRepository orders;

    public ListOrdersHandler(OrderRepository orders) {
        this.orders = orders;
    }

    /** Most recent first. */
    @Transactional(readOnly = true)
    public Page<OrderResult> handle(ListOrdersQuery query) {
        var page = query.asAdministrator()
                ? orders.findAll(query.pageRequest())
                : orders.findByCustomer(query.requestedBy(), query.pageRequest());
        return page.map(OrderResult::from);
    }
}
