package com.ecommerce.domain.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.domain.shared.DomainValidationException;
import com.ecommerce.domain.shared.Quantity;
import org.junit.jupiter.api.Test;

class StockValuesTest {

    @Test
    void aStockLevelGoesFromZeroToTheLimit() {
        assertThat(new StockLevel(0).units()).isZero();
        assertThat(new StockLevel(StockLevel.MAX_UNITS).units()).isEqualTo(StockLevel.MAX_UNITS);
        assertThatThrownBy(() -> new StockLevel(-1)).isInstanceOf(DomainValidationException.class);
        assertThatThrownBy(() -> new StockLevel(StockLevel.MAX_UNITS + 1))
                .isInstanceOf(DomainValidationException.class);
    }

    @Test
    void aQuantityIsAtLeastOne() {
        assertThat(new Quantity(1).units()).isEqualTo(1);
        assertThatThrownBy(() -> new Quantity(0)).isInstanceOf(DomainValidationException.class);
        assertThatThrownBy(() -> new Quantity(-3)).isInstanceOf(DomainValidationException.class);
    }
}
