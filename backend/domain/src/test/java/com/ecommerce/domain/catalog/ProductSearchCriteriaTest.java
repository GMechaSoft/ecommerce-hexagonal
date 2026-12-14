package com.ecommerce.domain.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.domain.shared.DomainValidationException;
import com.ecommerce.domain.shared.Money;
import org.junit.jupiter.api.Test;

class ProductSearchCriteriaTest {

    @Test
    void treatsBlankFiltersAsAbsentAndNormalizesTheCategory() {
        var criteria = new ProductSearchCriteria("  ", " Home   Office ", null, null, ProductStatus.ANY,
                ProductSort.NAME);

        assertThat(criteria.text()).isNull();
        assertThat(criteria.category()).isEqualTo("Home Office");
    }

    @Test
    void rejectsAnInvertedPriceRange() {
        assertThatThrownBy(() -> new ProductSearchCriteria(null, null, Money.of("10"), Money.of("5"),
                ProductStatus.ACTIVE, ProductSort.NAME))
                .isInstanceOf(DomainValidationException.class);
    }

    @Test
    void activeOnlyKeepsTheOtherFilters() {
        var criteria = new ProductSearchCriteria("lap", "Computers", Money.of("1"), Money.of("9"),
                ProductStatus.INACTIVE, ProductSort.PRICE_DESC);

        var restricted = criteria.activeOnly();

        assertThat(restricted.status()).isEqualTo(ProductStatus.ACTIVE);
        assertThat(restricted).usingRecursiveComparison().ignoringFields("status").isEqualTo(criteria);
    }
}
