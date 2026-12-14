package com.ecommerce.domain.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.domain.shared.DomainValidationException;
import com.ecommerce.domain.shared.Money;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class ProductTest {

    private static final Instant NOW = Instant.parse("2026-12-13T10:00:00Z");
    private static final Sku SKU = new Sku("LAP-1");

    @Test
    void createsAnActiveProductWithNormalizedValues() {
        var product = Product.create(SKU, "  Laptop ", "   ", "  Home   Office ", Money.of("999.9"), NOW);

        assertThat(product.id()).isNotNull();
        assertThat(product.name()).isEqualTo("Laptop");
        assertThat(product.description()).isNull();
        assertThat(product.category()).isEqualTo("Home Office");
        assertThat(product.price()).isEqualTo(Money.of("999.90"));
        assertThat(product.isActive()).isTrue();
        assertThat(product.createdAt()).isEqualTo(NOW);
    }

    @Test
    void rejectsAZeroPrice() {
        assertThatThrownBy(() -> Product.create(SKU, "Laptop", null, "Computers", Money.of("0"), NOW))
                .isInstanceOf(DomainValidationException.class)
                .hasMessageContaining("price");
    }

    @Test
    void rejectsABlankNameOrCategory() {
        assertThatThrownBy(() -> Product.create(SKU, " ", null, "Computers", Money.of("1"), NOW))
                .isInstanceOf(DomainValidationException.class);
        assertThatThrownBy(() -> Product.create(SKU, "Laptop", null, " ", Money.of("1"), NOW))
                .isInstanceOf(DomainValidationException.class);
    }

    @Test
    void rejectsTextLongerThanItsColumn() {
        var longDescription = "d".repeat(Product.MAX_DESCRIPTION_LENGTH + 1);

        assertThatThrownBy(() -> Product.create(SKU, "Laptop", longDescription, "Computers", Money.of("1"), NOW))
                .isInstanceOf(DomainValidationException.class);
    }

    @Test
    void updatesTheEditableData() {
        var product = Product.create(SKU, "Laptop", null, "Computers", Money.of("1000"), NOW);

        product.update("Laptop Pro", "Faster", "Computers", Money.of("1200"));

        assertThat(product.name()).isEqualTo("Laptop Pro");
        assertThat(product.description()).isEqualTo("Faster");
        assertThat(product.price()).isEqualTo(Money.of("1200"));
        assertThat(product.sku()).isEqualTo(SKU);
    }

    @Test
    void aFailedUpdateChangesNothing() {
        var product = Product.create(SKU, "Laptop", null, "Computers", Money.of("1000"), NOW);

        assertThatThrownBy(() -> product.update("Laptop Pro", null, "Computers", Money.of("0")))
                .isInstanceOf(DomainValidationException.class);

        assertThat(product.name()).isEqualTo("Laptop");
        assertThat(product.price()).isEqualTo(Money.of("1000"));
    }

    @Test
    void deactivatesAndActivatesAgain() {
        var product = Product.create(SKU, "Laptop", null, "Computers", Money.of("1000"), NOW);

        product.deactivate();
        assertThat(product.isActive()).isFalse();

        product.activate();
        assertThat(product.isActive()).isTrue();
    }
}
