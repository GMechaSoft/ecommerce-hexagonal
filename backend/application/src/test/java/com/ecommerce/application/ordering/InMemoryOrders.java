package com.ecommerce.application.ordering;

import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.ordering.Order;
import com.ecommerce.domain.ordering.OrderId;
import com.ecommerce.domain.ordering.OrderRepository;
import com.ecommerce.domain.shared.Page;
import com.ecommerce.domain.shared.PageRequest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

final class InMemoryOrders implements OrderRepository {

    final List<Order> orders = new ArrayList<>();

    @Override
    public void add(Order order) {
        orders.add(order);
    }

    @Override
    public Optional<Order> findById(OrderId id) {
        return orders.stream().filter(order -> order.id().equals(id)).findFirst();
    }

    @Override
    public long countPlacedSince(UserId customerId, Instant since) {
        return orders.stream()
                .filter(order -> order.customerId().equals(customerId) && !order.placedAt().isBefore(since))
                .count();
    }

    @Override
    public Page<Order> findByCustomer(UserId customerId, PageRequest pageRequest) {
        return page(order -> order.customerId().equals(customerId), pageRequest);
    }

    @Override
    public Page<Order> findAll(PageRequest pageRequest) {
        return page(order -> true, pageRequest);
    }

    private Page<Order> page(Predicate<Order> filter, PageRequest pageRequest) {
        var matching = orders.stream().filter(filter).sorted(Comparator.comparing(Order::placedAt).reversed()).toList();
        var items = matching.stream().skip(pageRequest.offset()).limit(pageRequest.size()).toList();
        return Page.of(items, pageRequest, matching.size());
    }
}
