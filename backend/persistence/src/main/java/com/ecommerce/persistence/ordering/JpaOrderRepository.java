package com.ecommerce.persistence.ordering;

import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.ordering.Order;
import com.ecommerce.domain.ordering.OrderId;
import com.ecommerce.domain.ordering.OrderRepository;
import com.ecommerce.domain.shared.Page;
import com.ecommerce.domain.shared.PageRequest;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.time.Instant;
import java.util.Optional;

/** {@link OrderRepository} on JPA. Lists end with the id, so equal times keep their place. */
public class JpaOrderRepository implements OrderRepository {

    private static final String NEWEST_FIRST = " ORDER BY o.placedAt DESC, o.id";

    private final EntityManager entityManager;

    public JpaOrderRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public void add(Order order) {
        entityManager.persist(OrderMapper.toEntity(order));
    }

    @Override
    public Optional<Order> findById(OrderId id) {
        return Optional.ofNullable(entityManager.find(OrderEntity.class, id.value())).map(OrderMapper::toDomain);
    }

    @Override
    public long countPlacedSince(UserId customerId, Instant since) {
        return entityManager.createQuery("SELECT count(o) FROM OrderEntity o"
                        + " WHERE o.customerId = :customerId AND o.placedAt >= :since", Long.class)
                .setParameter("customerId", customerId.value())
                .setParameter("since", since)
                .getSingleResult();
    }

    @Override
    public Page<Order> findByCustomer(UserId customerId, PageRequest pageRequest) {
        var where = " WHERE o.customerId = :customerId";
        var rows = entityManager.createQuery("SELECT o FROM OrderEntity o" + where + NEWEST_FIRST, OrderEntity.class)
                .setParameter("customerId", customerId.value());
        var total = entityManager.createQuery("SELECT count(o) FROM OrderEntity o" + where, Long.class)
                .setParameter("customerId", customerId.value())
                .getSingleResult();
        return page(rows, pageRequest, total);
    }

    @Override
    public Page<Order> findAll(PageRequest pageRequest) {
        var rows = entityManager.createQuery("SELECT o FROM OrderEntity o" + NEWEST_FIRST, OrderEntity.class);
        var total = entityManager.createQuery("SELECT count(o) FROM OrderEntity o", Long.class).getSingleResult();
        return page(rows, pageRequest, total);
    }

    private static Page<Order> page(TypedQuery<OrderEntity> query, PageRequest pageRequest, long total) {
        var orders = query.setFirstResult(Math.toIntExact(pageRequest.offset()))
                .setMaxResults(pageRequest.size())
                .getResultList()
                .stream()
                .map(OrderMapper::toDomain)
                .toList();
        return Page.of(orders, pageRequest, total);
    }
}
