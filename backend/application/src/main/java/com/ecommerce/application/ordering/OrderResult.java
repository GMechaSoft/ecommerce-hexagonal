package com.ecommerce.application.ordering;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.identity.User;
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

/**
 * An order as handlers return it, with its customer and what each line was when it was bought.
 * Amounts are plain numbers with two decimals.
 */
public record OrderResult(OrderId id, Customer customer, Instant placedAt, OrderOrigin origin, List<Line> lines,
                          List<Discount> discounts, BigDecimal subtotal, int discountPercentage,
                          BigDecimal discountAmount, BigDecimal total) {

    /** {@code customer} must be the one who placed the order. */
    public static OrderResult from(Order order, Customer customer) {
        if (!customer.id().equals(order.customerId())) {
            throw new IllegalArgumentException("customer " + customer.id() + " did not place order " + order.id());
        }
        return new OrderResult(order.id(), customer, order.placedAt(), order.origin(),
                order.lines().stream().map(Line::from).toList(),
                order.discounts().stream().map(Discount::from).toList(),
                order.subtotal().amount(), order.discountPercentage().value(), order.discountAmount().amount(),
                order.total().amount());
    }

    /** Who placed the order, as the account is now (users cannot change these fields). */
    public record Customer(UserId id, String email, String fullName) {

        public static Customer from(User user) {
            return new Customer(user.id(), user.email().value(), user.fullName());
        }
    }

    /** {@code sku} and {@code name} are the product's when the order was placed. */
    public record Line(ProductId productId, String sku, String name, int quantity, BigDecimal unitPrice,
                       BigDecimal lineTotal) {

        static Line from(OrderLine line) {
            return new Line(line.productId(), line.sku().value(), line.productName(), line.quantity().units(),
                    line.unitPrice().amount(), line.lineTotal().amount());
        }
    }

    public record Discount(DiscountRule rule, int percentage) {

        static Discount from(AppliedDiscount discount) {
            return new Discount(discount.rule(), discount.percentage().value());
        }
    }
}
