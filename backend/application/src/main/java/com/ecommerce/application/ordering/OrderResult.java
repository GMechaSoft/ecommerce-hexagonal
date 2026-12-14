package com.ecommerce.application.ordering;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.ordering.AppliedDiscount;
import com.ecommerce.domain.ordering.DiscountRule;
import com.ecommerce.domain.ordering.Order;
import com.ecommerce.domain.ordering.OrderId;
import com.ecommerce.domain.ordering.OrderLine;
import com.ecommerce.domain.ordering.OrderOrigin;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** An order as handlers return it. Amounts are plain numbers with two decimals. */
public record OrderResult(OrderId id, UserId customerId, Instant placedAt, OrderOrigin origin, List<Line> lines,
                          List<Discount> discounts, BigDecimal subtotal, int discountPercentage,
                          BigDecimal discountAmount, BigDecimal total) {

    public static OrderResult from(Order order) {
        return new OrderResult(order.id(), order.customerId(), order.placedAt(), order.origin(),
                order.lines().stream().map(Line::from).toList(),
                order.discounts().stream().map(Discount::from).toList(),
                order.subtotal().amount(), order.discountPercentage().value(), order.discountAmount().amount(),
                order.total().amount());
    }

    public record Line(ProductId productId, int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {

        static Line from(OrderLine line) {
            return new Line(line.productId(), line.quantity().units(), line.unitPrice().amount(),
                    line.lineTotal().amount());
        }
    }

    public record Discount(DiscountRule rule, int percentage) {

        static Discount from(AppliedDiscount discount) {
            return new Discount(discount.rule(), discount.percentage().value());
        }
    }
}
