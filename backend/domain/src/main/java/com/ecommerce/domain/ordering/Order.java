package com.ecommerce.domain.ordering;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.shared.DomainValidationException;
import com.ecommerce.domain.shared.Money;
import com.ecommerce.domain.shared.Percentage;
import com.ecommerce.domain.shared.Preconditions;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;

/**
 * A placed order. It is immutable: there is no cancellation (docs/requirements.md), so the
 * amounts are computed once, when it is created, and stored as they were.
 *
 * <p>The discount percentages add up and apply once to the subtotal; the discounted amount is
 * rounded half up to cents, and the total is the subtotal minus that amount.
 */
public final class Order {

    public static final int MAX_LINES = 50;

    private final OrderId id;
    private final UserId customerId;
    private final Instant placedAt;
    private final OrderOrigin origin;
    private final List<OrderLine> lines;
    private final List<AppliedDiscount> discounts;
    private final Money subtotal;
    private final Percentage discountPercentage;
    private final Money discountAmount;
    private final Money total;

    private Order(OrderId id, UserId customerId, Instant placedAt, OrderOrigin origin, List<OrderLine> lines,
                  List<AppliedDiscount> discounts, Money subtotal, Percentage discountPercentage,
                  Money discountAmount, Money total) {
        this.id = id;
        this.customerId = customerId;
        this.placedAt = placedAt;
        this.origin = origin;
        this.lines = List.copyOf(lines);
        this.discounts = List.copyOf(discounts);
        this.subtotal = subtotal;
        this.discountPercentage = discountPercentage;
        this.discountAmount = discountAmount;
        this.total = total;
    }

    /**
     * A new order. Validates the lines and the discounts, and computes the amounts.
     *
     * @param discounts the rules the order met, as {@link DiscountPolicy} returns them; empty
     *                  when none applies
     */
    public static Order create(UserId customerId, OrderOrigin origin, List<OrderLine> lines,
                               List<AppliedDiscount> discounts, Instant placedAt) {
        Preconditions.requireValue(customerId, "customerId");
        Preconditions.requireValue(origin, "origin");
        Preconditions.requireValue(placedAt, "placedAt");
        requireValidLines(lines);
        var discountPercentage = sumOf(discounts);
        var subtotal = subtotalOf(lines);
        var discountAmount = discountPercentage.of(subtotal);
        var total = new Money(subtotal.amount().subtract(discountAmount.amount()));
        return new Order(OrderId.newId(), customerId, placedAt, origin, lines, discounts, subtotal,
                discountPercentage, discountAmount, total);
    }

    /** Rebuilds a stored order without validating it again; only mappers call this. */
    public static Order reconstitute(OrderId id, UserId customerId, Instant placedAt, OrderOrigin origin,
                                     List<OrderLine> lines, List<AppliedDiscount> discounts, Money subtotal,
                                     Percentage discountPercentage, Money discountAmount, Money total) {
        return new Order(id, customerId, placedAt, origin, lines, discounts, subtotal, discountPercentage,
                discountAmount, total);
    }

    private static void requireValidLines(List<OrderLine> lines) {
        Preconditions.requireValue(lines, "lines");
        if (lines.isEmpty() || lines.size() > MAX_LINES) {
            throw new DomainValidationException("an order must have between 1 and " + MAX_LINES + " lines");
        }
        var products = new HashSet<ProductId>();
        for (var line : lines) {
            Preconditions.requireValue(line, "line");
            if (!products.add(line.productId())) {
                throw new DomainValidationException("product " + line.productId() + " appears in more than one line");
            }
        }
    }

    /** Fails if two discounts share a rule or the percentages add up to more than 100 %. */
    private static Percentage sumOf(List<AppliedDiscount> discounts) {
        Preconditions.requireValue(discounts, "discounts");
        var rules = new HashSet<DiscountRule>();
        var sum = new Percentage(0);
        for (var discount : discounts) {
            Preconditions.requireValue(discount, "discount");
            if (!rules.add(discount.rule())) {
                throw new DomainValidationException("discount " + discount.rule() + " is applied twice");
            }
            sum = sum.plus(discount.percentage());
        }
        return sum;
    }

    private static Money subtotalOf(List<OrderLine> lines) {
        var sum = lines.stream().map(OrderLine::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (sum.compareTo(Money.MAX) > 0) {
            throw new OrderAmountTooLargeException();
        }
        return new Money(sum);
    }

    public OrderId id() {
        return id;
    }

    public UserId customerId() {
        return customerId;
    }

    public Instant placedAt() {
        return placedAt;
    }

    public OrderOrigin origin() {
        return origin;
    }

    public List<OrderLine> lines() {
        return lines;
    }

    public List<AppliedDiscount> discounts() {
        return discounts;
    }

    public Money subtotal() {
        return subtotal;
    }

    public Percentage discountPercentage() {
        return discountPercentage;
    }

    public Money discountAmount() {
        return discountAmount;
    }

    public Money total() {
        return total;
    }
}
