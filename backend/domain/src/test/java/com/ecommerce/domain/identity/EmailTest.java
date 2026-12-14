package com.ecommerce.domain.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.domain.shared.DomainValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class EmailTest {

    @Test
    void stripsAndLowerCasesTheAddress() {
        assertThat(new Email("  Ana.Gomez@Example.COM ").value()).isEqualTo("ana.gomez@example.com");
    }

    @Test
    void twoSpellingsOfTheSameAddressAreEqual() {
        assertThat(new Email("ANA@example.com")).isEqualTo(new Email("ana@EXAMPLE.com"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "ana", "ana@", "@example.com", "ana@example", "ana gomez@example.com"})
    void rejectsMissingOrMalformedAddresses(String raw) {
        assertThatThrownBy(() -> new Email(raw)).isInstanceOf(DomainValidationException.class);
    }

    @Test
    void rejectsAnAddressLongerThan254Characters() {
        var local = "a".repeat(250);

        assertThatThrownBy(() -> new Email(local + "@x.co"))
                .isInstanceOf(DomainValidationException.class)
                .hasMessageContaining("254");
    }
}
