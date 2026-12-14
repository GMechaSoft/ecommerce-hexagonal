package com.ecommerce.composition.ordering;

import com.ecommerce.domain.ordering.DiscountSettings;
import com.ecommerce.domain.shared.Percentage;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * {@code app.ordering.discounts.*}: the values of the discount rules (docs/requirements.md).
 * The defaults cover the demo; each one can be overridden with an environment variable such as
 * {@code APP_ORDERING_DISCOUNTS_PROMOTION_END}. Invalid values stop the application at startup.
 *
 * @param promotionStart            first day of the promotion, included
 * @param promotionEnd              last day of the promotion, included
 * @param zone                      time zone in which the day of an order is read
 * @param frequentCustomerMinOrders N: earlier orders that make a customer frequent
 * @param frequentCustomerDays      D: how many days back those orders count
 */
@ConfigurationProperties("app.ordering.discounts")
record DiscountProperties(@DefaultValue("2026-01-01") LocalDate promotionStart,
                          @DefaultValue("2027-12-31") LocalDate promotionEnd,
                          @DefaultValue("America/Bogota") ZoneId zone,
                          @DefaultValue("10") int promotionPeriodPercentage,
                          @DefaultValue("50") int randomOrderPercentage,
                          @DefaultValue("5") int frequentCustomerPercentage,
                          @DefaultValue("3") int frequentCustomerMinOrders,
                          @DefaultValue("30") int frequentCustomerDays) {

    DiscountSettings toSettings() {
        return new DiscountSettings(promotionStart, promotionEnd, zone, new Percentage(promotionPeriodPercentage),
                new Percentage(randomOrderPercentage), new Percentage(frequentCustomerPercentage),
                frequentCustomerMinOrders, frequentCustomerDays);
    }
}
