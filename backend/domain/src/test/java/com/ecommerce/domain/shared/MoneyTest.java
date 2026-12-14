package com.ecommerce.domain.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MoneyTest {

    @Test
    void keepsTwoDecimals() {
        assertThat(Money.of("10").amount()).isEqualTo(new BigDecimal("10.00"));
        assertThat(Money.of("10.5").toString()).isEqualTo("10.50");
    }

    @Test
    void acceptsTrailingZerosBeyondTwoDecimals() {
        assertThat(Money.of("10.500")).isEqualTo(Money.of("10.5"));
    }

    @Test
    void comparesByAmount() {
        assertThat(Money.of("2.00")).isGreaterThan(Money.of("1.99"));
        assertThat(Money.of("0").isPositive()).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"10.001", "-1", "10000000000.00", "abc"})
    void rejectsMoreDecimalsNegativeTooLargeOrNotANumber(String amount) {
        assertThatThrownBy(() -> Money.of(amount)).isInstanceOf(DomainValidationException.class);
    }
}
