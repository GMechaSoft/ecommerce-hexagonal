package com.ecommerce.domain.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class PercentageTest {

    @Test
    void acceptsZeroToOneHundred() {
        assertThat(new Percentage(0).isZero()).isTrue();
        assertThat(new Percentage(100).value()).isEqualTo(100);
        assertThatThrownBy(() -> new Percentage(-1)).isInstanceOf(DomainValidationException.class);
        assertThatThrownBy(() -> new Percentage(101)).isInstanceOf(DomainValidationException.class);
    }

    @Test
    void addsUpToOneHundredAtMost() {
        assertThat(new Percentage(60).plus(new Percentage(5))).isEqualTo(new Percentage(65));
        assertThatThrownBy(() -> new Percentage(60).plus(new Percentage(41)))
                .isInstanceOf(DomainValidationException.class);
    }

    @Test
    void takesItsShareOfAnAmountRoundingHalfUp() {
        assertThat(new Percentage(10).of(Money.of("199.99"))).isEqualTo(Money.of("20.00"));
        assertThat(new Percentage(5).of(Money.of("0.10"))).isEqualTo(Money.of("0.01"));
        assertThat(new Percentage(5).of(Money.of("0.09"))).isEqualTo(Money.of("0.00"));
        assertThat(new Percentage(65).of(Money.of("100"))).isEqualTo(Money.of("65"));
    }
}
