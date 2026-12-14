package com.ecommerce.persistence.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.domain.catalog.Product;
import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.catalog.ProductRepository;
import com.ecommerce.domain.catalog.Sku;
import com.ecommerce.domain.shared.Money;
import com.ecommerce.persistence.AdaptersTestConfiguration;
import jakarta.persistence.PersistenceException;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import(AdaptersTestConfiguration.class)
class JpaProductRepositoryTest {

    private static final Instant NOW = Instant.parse("2026-12-13T10:00:00.123456Z");

    @Autowired
    private ProductRepository products;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void storesAndReadsBackAProduct() {
        var laptop = product("LAP-1", "999.90");

        products.save(laptop);
        flushAndClear();

        assertThat(products.findById(laptop.id()).orElseThrow()).usingRecursiveComparison().isEqualTo(laptop);
        assertThat(products.findById(ProductId.newId())).isEmpty();
    }

    @Test
    void answersWhetherASkuExists() {
        products.save(product("LAP-1", "10"));
        flushAndClear();

        assertThat(products.existsBySku(new Sku("lap-1"))).isTrue();
        assertThat(products.existsBySku(new Sku("LAP-2"))).isFalse();
    }

    @Test
    void updatesTheStoredRowAndItsVersion() {
        var laptop = product("LAP-1", "10");
        products.save(laptop);
        flushAndClear();

        var loaded = products.findById(laptop.id()).orElseThrow();
        loaded.update("Laptop Pro", "Faster", "Computers", Money.of("20"));
        loaded.deactivate();
        products.save(loaded);
        flushAndClear();

        var stored = products.findById(laptop.id()).orElseThrow();
        assertThat(stored.name()).isEqualTo("Laptop Pro");
        assertThat(stored.price()).isEqualTo(Money.of("20"));
        assertThat(stored.isActive()).isFalse();
        assertThat(entityManager.find(ProductEntity.class, laptop.id().value())).extracting(row -> row.version)
                .isEqualTo(1L);
    }

    @Test
    void theDatabaseRejectsADuplicateSku() {
        products.save(product("LAP-1", "10"));
        products.save(product("LAP-1", "20"));

        assertThatThrownBy(entityManager::flush).isInstanceOf(PersistenceException.class);
    }

    private static Product product(String sku, String price) {
        return Product.create(new Sku(sku), "Laptop", null, "Computers", Money.of(price), NOW);
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
