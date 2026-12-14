package com.ecommerce.persistence.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.domain.catalog.Product;
import com.ecommerce.domain.catalog.Sku;
import com.ecommerce.domain.shared.Money;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class ProductMapperTest {

    private final Product product = Product.create(new Sku("LAP-1"), "Laptop", "Fast", "Computers",
            Money.of("999.90"), Instant.parse("2026-12-13T10:00:00Z"));

    @Test
    void roundTripKeepsEveryField() {
        product.deactivate();

        var back = ProductMapper.toDomain(ProductMapper.toEntity(product));

        assertThat(back).usingRecursiveComparison().isEqualTo(product);
    }

    @Test
    void copyIntoKeepsTheIdentityAndTheVersionOfTheManagedRow() {
        var managed = ProductMapper.toEntity(product);
        managed.version = 3;
        product.update("Laptop Pro", null, "Computers", Money.of("1200"));

        ProductMapper.copyInto(product, managed);

        assertThat(managed.name).isEqualTo("Laptop Pro");
        assertThat(managed.description).isNull();
        assertThat(managed.sku).isEqualTo("LAP-1");
        assertThat(managed.version).isEqualTo(3);
    }
}
