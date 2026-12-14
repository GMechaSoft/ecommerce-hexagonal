package com.ecommerce.domain.ordering;

import com.ecommerce.domain.shared.DomainValidationException;
import com.ecommerce.domain.shared.Percentage;
import com.ecommerce.domain.shared.Preconditions;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * The configurable values of the discount rules (docs/requirements.md). Invalid settings stop
 * the application at startup instead of producing wrong prices.
 *
 * @param promotionStart            first day of the promotion, included
 * @param promotionEnd              last day of the promotion, included
 * @param zone                      the time zone in which an order's date is read
 * @param frequentCustomerMinOrders N: earlier orders that make a customer frequent
 * @param frequentCustomerDays      D: how many days back those orders count
 */
public record DiscountSettings(LocalDate promotionStart, LocalDate promotionEnd, ZoneId zone,
                               Percentage promotionPeriod, Percentage randomOrder, Percentage frequentCustomer,
                               int frequentCustomerMinOrders, int frequentCustomerDays) {

    public DiscountSettings {
        Preconditions.requireValue(promotionStart, "promotionStart");
        Preconditions.requireValue(promotionEnd, "promotionEnd");
        Preconditions.requireValue(zone, "zone");
        Preconditions.requireValue(promotionPeriod, "promotionPeriod");
        Preconditions.requireValue(randomOrder, "randomOrder");
        Preconditions.requireValue(frequentCustomer, "frequentCustomer");
        if (promotionEnd.isBefore(promotionStart)) {
            throw new DomainValidationException("promotionEnd must not be before promotionStart");
        }
        // Fails when an order that meets every rule would get more than 100 %.
        promotionPeriod.plus(randomOrder).plus(frequentCustomer);
        if (frequentCustomerMinOrders < 1) {
            throw new DomainValidationException("frequentCustomerMinOrders must be at least 1");
        }
        if (frequentCustomerDays < 1) {
            throw new DomainValidationException("frequentCustomerDays must be at least 1");
        }
    }
}
