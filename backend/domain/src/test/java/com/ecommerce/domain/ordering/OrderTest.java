package com.ecommerce.domain.ordering;

import static com.ecommerce.domain.ordering.OrderFixtures.line;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.shared.DomainValidationException;
import com.ecommerce.domain.shared.Money;
import com.ecommerce.domain.shared.Percentage;
import com.ecommerce.domain.shared.Quantity;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrderTest {

    private static final UserId CUSTOMER = UserId.newId();
    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");

    @Test
    void addsUpTheLinesWithoutDiscount() {
        var order = Order.create(CUSTOMER, OrderOrigin.MANUAL, List.of(line(2, "10.50"), line(1, "4.00")), List.of(),
                NOW);

        assertThat(order.subtotal()).isEqualTo(Money.of("25.00"));
        assertThat(order.discountPercentage()).isEqualTo(new Percentage(0));
        assertThat(order.discountAmount()).isEqualTo(Money.of("0"));
        assertThat(order.total()).isEqualTo(Money.of("25.00"));
        assertThat(order.lines().getFirst().lineTotal()).isEqualTo(Money.of("21.00"));
    }

    @Test
    void addsTheDiscountsAndAppliesThemOnceToTheSubtotal() {
        var discounts = List.of(discount(DiscountRule.PROMOTION_PERIOD, 10), discount(DiscountRule.RANDOM_ORDER, 50),
                discount(DiscountRule.FREQUENT_CUSTOMER, 5));

        var order = Order.create(CUSTOMER, OrderOrigin.RANDOM, List.of(line(1, "100.00")), discounts, NOW);

        assertThat(order.discountPercentage()).isEqualTo(new Percentage(65));
        assertThat(order.discountAmount()).isEqualTo(Money.of("65.00"));
        assertThat(order.total()).isEqualTo(Money.of("35.00"));
    }

    @Test
    void roundsTheDiscountHalfUpToCents() {
        var order = Order.create(CUSTOMER, OrderOrigin.MANUAL, List.of(line(1, "0.30")),
                List.of(discount(DiscountRule.FREQUENT_CUSTOMER, 5)), NOW);

        assertThat(order.discountAmount()).isEqualTo(Money.of("0.02"));
        assertThat(order.total()).isEqualTo(Money.of("0.28"));
    }

    @Test
    void needsBetweenOneAndFiftyLines() {
        assertThatThrownBy(() -> create(List.of())).isInstanceOf(DomainValidationException.class);
        var tooMany = Collections.nCopies(Order.MAX_LINES + 1, 0).stream().map(i -> line(1, "1")).toList();
        assertThatThrownBy(() -> create(tooMany)).isInstanceOf(DomainValidationException.class);
    }

    @Test
    void rejectsAProductInTwoLines() {
        var product = ProductId.newId();
        var lines = List.of(new OrderLine(product, new Quantity(1), Money.of("1")),
                new OrderLine(product, new Quantity(2), Money.of("1")));

        assertThatThrownBy(() -> create(lines)).isInstanceOf(DomainValidationException.class)
                .hasMessageContaining("more than one line");
    }

    @Test
    void rejectsTheSameRuleTwice() {
        var discounts = List.of(discount(DiscountRule.PROMOTION_PERIOD, 10), discount(DiscountRule.PROMOTION_PERIOD, 10));

        assertThatThrownBy(() -> Order.create(CUSTOMER, OrderOrigin.MANUAL, List.of(line(1, "1")), discounts, NOW))
                .isInstanceOf(DomainValidationException.class);
    }

    @Test
    void rejectsASubtotalThatDoesNotFitInAnAmount() {
        var lines = List.of(line(OrderLine.MAX_QUANTITY, Money.MAX.toPlainString()));

        assertThatThrownBy(() -> create(lines)).isInstanceOf(OrderAmountTooLargeException.class);
    }

    @Test
    void linesRejectQuantitiesAboveTheMaximumAndNonPositivePrices() {
        assertThatThrownBy(() -> line(OrderLine.MAX_QUANTITY + 1, "1")).isInstanceOf(DomainValidationException.class);
        assertThatThrownBy(() -> line(1, "0")).isInstanceOf(DomainValidationException.class);
    }

    private static Order create(List<OrderLine> lines) {
        return Order.create(CUSTOMER, OrderOrigin.MANUAL, lines, List.of(), NOW);
    }

    private static AppliedDiscount discount(DiscountRule rule, int percentage) {
        return new AppliedDiscount(rule, new Percentage(percentage));
    }
}
