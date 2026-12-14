package com.ecommerce.persistence.ordering;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.catalog.Sku;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.ordering.AppliedDiscount;
import com.ecommerce.domain.ordering.DiscountRule;
import com.ecommerce.domain.ordering.Order;
import com.ecommerce.domain.ordering.OrderId;
import com.ecommerce.domain.ordering.OrderLine;
import com.ecommerce.domain.ordering.OrderOrigin;
import com.ecommerce.domain.shared.Money;
import com.ecommerce.domain.shared.Percentage;
import com.ecommerce.domain.shared.Quantity;
import java.util.ArrayList;

/**
 * Hand-written mapping between an order and its rows (ADR 0004). There is no {@code copyInto}:
 * an order never changes after it is inserted. Stateless.
 */
final class OrderMapper {

    private OrderMapper() {
    }

    static Order toDomain(OrderEntity entity) {
        return Order.reconstitute(
                new OrderId(entity.id),
                new UserId(entity.customerId),
                entity.placedAt,
                OrderOrigin.valueOf(entity.origin),
                entity.lines.stream()
                        .map(line -> new OrderLine(new ProductId(line.productId), new Sku(line.sku),
                                line.productName, new Quantity(line.quantity), new Money(line.unitPrice)))
                        .toList(),
                entity.discounts.stream()
                        .map(discount -> new AppliedDiscount(DiscountRule.valueOf(discount.rule),
                                new Percentage(discount.percentage)))
                        .toList(),
                new Money(entity.subtotal),
                new Percentage(entity.discountPercentage),
                new Money(entity.discountAmount),
                new Money(entity.total));
    }

    static OrderEntity toEntity(Order order) {
        var entity = new OrderEntity();
        entity.id = order.id().value();
        entity.customerId = order.customerId().value();
        entity.placedAt = order.placedAt();
        entity.origin = order.origin().name();
        entity.subtotal = order.subtotal().amount();
        entity.discountPercentage = order.discountPercentage().value();
        entity.discountAmount = order.discountAmount().amount();
        entity.total = order.total().amount();
        entity.lines = new ArrayList<>(order.lines().stream()
                .map(line -> new OrderLineEmbeddable(line.productId().value(), line.sku().value(),
                        line.productName(), line.quantity().units(), line.unitPrice().amount()))
                .toList());
        entity.discounts = new ArrayList<>(order.discounts().stream()
                .map(discount -> new OrderDiscountEmbeddable(discount.rule().name(), discount.percentage().value()))
                .toList());
        return entity;
    }
}
