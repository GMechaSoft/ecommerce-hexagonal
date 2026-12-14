package com.ecommerce.application.ordering;

import com.ecommerce.domain.identity.User;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.identity.UserRepository;
import com.ecommerce.domain.ordering.Order;
import com.ecommerce.domain.shared.Page;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Turns orders into results with their customer, reading the customers of a whole page in one
 * query instead of one per order.
 */
final class OrderResults {

    private final UserRepository users;

    OrderResults(UserRepository users) {
        this.users = users;
    }

    OrderResult of(Order order) {
        return of(List.of(order)).getFirst();
    }

    Page<OrderResult> of(Page<Order> page) {
        return new Page<>(of(page.items()), page.page(), page.size(), page.totalItems());
    }

    private List<OrderResult> of(List<Order> orders) {
        var ids = orders.stream().map(Order::customerId).distinct().toList();
        Map<UserId, OrderResult.Customer> customers = users.findAllById(ids).stream()
                .collect(Collectors.toMap(User::id, OrderResult.Customer::from, (a, b) -> a));
        return orders.stream()
                .map(order -> OrderResult.from(order, customerOf(order, customers)))
                .toList();
    }

    /** Users are never deleted and the database links each order to one, so it always exists. */
    private static OrderResult.Customer customerOf(Order order, Map<UserId, OrderResult.Customer> customers) {
        var customer = customers.get(order.customerId());
        if (customer == null) {
            throw new IllegalStateException("Order " + order.id() + " has no customer " + order.customerId());
        }
        return customer;
    }
}
