package com.ecommerce.application.catalog;

import com.ecommerce.domain.catalog.Product;
import com.ecommerce.domain.catalog.Sku;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.shared.Money;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

final class CatalogFixtures {

    static final Instant NOW = Instant.parse("2026-12-13T10:00:00Z");
    static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    static final UserId ADMIN = UserId.newId();

    private CatalogFixtures() {
    }

    static Product product(String sku) {
        return Product.create(new Sku(sku), "Product " + sku, null, "Computers", Money.of("100"), NOW);
    }
}
