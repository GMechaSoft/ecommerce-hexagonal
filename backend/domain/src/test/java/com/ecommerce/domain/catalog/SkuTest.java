package com.ecommerce.domain.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.domain.shared.DomainValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class SkuTest {

    @Test
    void stripsAndUpperCases() {
        assertThat(new Sku("  lap-13-pro ").value()).isEqualTo("LAP-13-PRO");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "A", "-ABC", "AB C", "ÑANDU", "AB_1"})
    void rejectsMissingOrMalformedCodes(String raw) {
        assertThatThrownBy(() -> new Sku(raw)).isInstanceOf(DomainValidationException.class);
    }

    @Test
    void rejectsCodesLongerThan40Characters() {
        assertThatThrownBy(() -> new Sku("A".repeat(41))).isInstanceOf(DomainValidationException.class);
    }
}
