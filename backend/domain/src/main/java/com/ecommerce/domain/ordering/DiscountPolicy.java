package com.ecommerce.domain.ordering;

import com.ecommerce.domain.shared.Percentage;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Decides which discount rules an order meets (docs/requirements.md). Every rule needs the
 * order to be placed inside the promotion dates; outside them there is no discount at all. A
 * rule configured at 0 % is not listed. Stateless: the caller supplies the facts.
 */
public final class DiscountPolicy {

    private final DiscountSettings settings;

    public DiscountPolicy(DiscountSettings settings) {
        this.settings = settings;
    }

    /** Whether the instant falls, in the configured zone, on a promotion day. */
    public boolean isPromotionPeriod(Instant at) {
        var day = LocalDate.ofInstant(at, settings.zone());
        return !day.isBefore(settings.promotionStart()) && !day.isAfter(settings.promotionEnd());
    }

    /** Start of the window in which earlier orders count towards a frequent customer. */
    public Instant frequentCustomerSince(Instant placedAt) {
        return placedAt.minus(Duration.ofDays(settings.frequentCustomerDays()));
    }

    /**
     * @param earlierOrders orders the customer placed since {@link #frequentCustomerSince},
     *                      not counting this one
     */
    public List<AppliedDiscount> discountsFor(Instant placedAt, OrderOrigin origin, long earlierOrders) {
        var discounts = new ArrayList<AppliedDiscount>();
        if (!isPromotionPeriod(placedAt)) {
            return discounts;
        }
        addIfPositive(discounts, DiscountRule.PROMOTION_PERIOD, settings.promotionPeriod());
        if (origin == OrderOrigin.RANDOM) {
            addIfPositive(discounts, DiscountRule.RANDOM_ORDER, settings.randomOrder());
        }
        if (earlierOrders >= settings.frequentCustomerMinOrders()) {
            addIfPositive(discounts, DiscountRule.FREQUENT_CUSTOMER, settings.frequentCustomer());
        }
        return discounts;
    }

    private static void addIfPositive(List<AppliedDiscount> discounts, DiscountRule rule, Percentage percentage) {
        if (!percentage.isZero()) {
            discounts.add(new AppliedDiscount(rule, percentage));
        }
    }
}
