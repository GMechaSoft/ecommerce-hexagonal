package com.ecommerce.domain.ordering;

import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.shared.Page;
import com.ecommerce.domain.shared.PageRequest;
import java.time.Instant;
import java.util.Optional;

/** Stores orders. Orders are only inserted: there is nothing to update. */
public interface OrderRepository {

    void add(Order order);

    Optional<Order> findById(OrderId id);

    /** Orders the customer placed at or after {@code since}. */
    long countPlacedSince(UserId customerId, Instant since);

    /** The customer's orders, most recent first. */
    Page<Order> findByCustomer(UserId customerId, PageRequest pageRequest);

    /** Every order, most recent first. */
    Page<Order> findAll(PageRequest pageRequest);
}
