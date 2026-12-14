package com.ecommerce.domain.ordering;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.domain.shared.DomainValidationException;
import com.ecommerce.domain.shared.Percentage;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class DiscountPolicyTest {

    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");
    private static final Instant INSIDE = Instant.parse("2026-12-14T10:00:00Z");

    private final DiscountPolicy policy = new DiscountPolicy(settings(10, 50, 5));

    @Test
    void aManualOrderInsideThePromotionGetsThePromotionDiscount() {
        assertThat(policy.discountsFor(INSIDE, OrderOrigin.MANUAL, 0))
                .containsExactly(discount(DiscountRule.PROMOTION_PERIOD, 10));
    }

    @Test
    void aRandomOrderOfAFrequentCustomerGetsEveryDiscount() {
        assertThat(policy.discountsFor(INSIDE, OrderOrigin.RANDOM, 3)).containsExactly(
                discount(DiscountRule.PROMOTION_PERIOD, 10),
                discount(DiscountRule.RANDOM_ORDER, 50),
                discount(DiscountRule.FREQUENT_CUSTOMER, 5));
    }

    @Test
    void aCustomerIsFrequentFromNEarlierOrders() {
        assertThat(policy.discountsFor(INSIDE, OrderOrigin.MANUAL, 2)).extracting(AppliedDiscount::rule)
                .doesNotContain(DiscountRule.FREQUENT_CUSTOMER);
        assertThat(policy.discountsFor(INSIDE, OrderOrigin.MANUAL, 3)).extracting(AppliedDiscount::rule)
                .contains(DiscountRule.FREQUENT_CUSTOMER);
    }

    @Test
    void outsideThePromotionThereIsNoDiscountAtAll() {
        var after = Instant.parse("2027-01-01T05:00:00Z");

        assertThat(policy.discountsFor(after, OrderOrigin.RANDOM, 10)).isEmpty();
    }

    @Test
    void readsTheDayInTheConfiguredZone() {
        // 2027-01-01T04:59Z is still 2026-12-31 in Bogota (UTC-5), the last promotion day.
        assertThat(policy.isPromotionPeriod(Instant.parse("2027-01-01T04:59:59Z"))).isTrue();
        assertThat(policy.isPromotionPeriod(Instant.parse("2027-01-01T05:00:00Z"))).isFalse();
        assertThat(policy.isPromotionPeriod(Instant.parse("2026-12-01T05:00:00Z"))).isTrue();
        assertThat(policy.isPromotionPeriod(Instant.parse("2026-12-01T04:59:59Z"))).isFalse();
    }

    @Test
    void countsEarlierOrdersFromDDaysBack() {
        assertThat(policy.frequentCustomerSince(INSIDE)).isEqualTo(Instant.parse("2026-11-14T10:00:00Z"));
    }

    @Test
    void leavesOutRulesConfiguredAtZero() {
        var noPromotionDiscount = new DiscountPolicy(settings(0, 50, 5));

        assertThat(noPromotionDiscount.discountsFor(INSIDE, OrderOrigin.RANDOM, 0))
                .containsExactly(discount(DiscountRule.RANDOM_ORDER, 50));
    }

    @Test
    void rejectsSettingsThatCouldGiveMoreThanOneHundredPercent() {
        assertThatThrownBy(() -> settings(10, 90, 5)).isInstanceOf(DomainValidationException.class);
    }

    @Test
    void rejectsAPromotionThatEndsBeforeItStarts() {
        assertThatThrownBy(() -> new DiscountSettings(LocalDate.parse("2026-12-31"), LocalDate.parse("2026-12-01"),
                BOGOTA, new Percentage(10), new Percentage(50), new Percentage(5), 3, 30))
                .isInstanceOf(DomainValidationException.class);
    }

    private static DiscountSettings settings(int promotion, int random, int frequent) {
        return new DiscountSettings(LocalDate.parse("2026-12-01"), LocalDate.parse("2026-12-31"), BOGOTA,
                new Percentage(promotion), new Percentage(random), new Percentage(frequent), 3, 30);
    }

    private static AppliedDiscount discount(DiscountRule rule, int percentage) {
        return new AppliedDiscount(rule, new Percentage(percentage));
    }
}
