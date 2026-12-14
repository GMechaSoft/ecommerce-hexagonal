package com.ecommerce.persistence.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.domain.catalog.Product;
import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.catalog.ProductRepository;
import com.ecommerce.domain.catalog.Sku;
import com.ecommerce.domain.inventory.StockLevel;
import com.ecommerce.domain.inventory.StockReader;
import com.ecommerce.domain.inventory.StockRepository;
import com.ecommerce.domain.inventory.StockSummary;
import com.ecommerce.domain.shared.Money;
import com.ecommerce.domain.shared.PageRequest;
import com.ecommerce.domain.shared.Quantity;
import com.ecommerce.persistence.AdaptersTestConfiguration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import(AdaptersTestConfiguration.class)
class JpaStockRepositoryTest {

    @Autowired
    private StockRepository stock;

    @Autowired
    private StockReader reader;

    @Autowired
    private ProductRepository products;

    @Test
    void registersAProductAndReadsItsStockWithItsData() {
        var id = productWithStock("STK-1", "Laptop", 0);

        assertThat(reader.findByProductId(id)).hasValue(
                new StockSummary(id, new Sku("STK-1"), "Laptop", true, new StockLevel(0)));
        assertThat(reader.findByProductId(ProductId.newId())).isEmpty();
    }

    @Test
    void increasesAndDecreasesTheStock() {
        var id = productWithStock("STK-1", "Laptop", 2);

        assertThat(stock.increase(id, new Quantity(3))).isTrue();
        assertThat(stock.decrease(id, new Quantity(5))).isTrue();

        assertThat(units(id)).isZero();
    }

    @Test
    void doesNotDecreaseMoreThanThereIs() {
        var id = productWithStock("STK-1", "Laptop", 2);

        assertThat(stock.decrease(id, new Quantity(3))).isFalse();

        assertThat(units(id)).isEqualTo(2);
    }

    @Test
    void doesNotIncreaseAboveTheLimit() {
        var id = productWithStock("STK-1", "Laptop", StockLevel.MAX_UNITS - 1);

        assertThat(stock.increase(id, new Quantity(2))).isFalse();
        assertThat(stock.increase(id, new Quantity(1))).isTrue();

        assertThat(units(id)).isEqualTo(StockLevel.MAX_UNITS);
    }

    @Test
    void doesNotChangeAnUnregisteredProduct() {
        assertThat(stock.increase(ProductId.newId(), new Quantity(1))).isFalse();
        assertThat(stock.decrease(ProductId.newId(), new Quantity(1))).isFalse();
    }

    @Test
    void listsStockByProductName() {
        var mouse = productWithStock("STK-2", "mouse", 1);
        var keyboard = productWithStock("STK-3", "Keyboard", 1);

        var page = reader.list(new PageRequest(0, PageRequest.MAX_SIZE));

        assertThat(page.items()).extracting(StockSummary::productId).containsSubsequence(keyboard, mouse);
        assertThat(page.totalItems()).isGreaterThanOrEqualTo(2);
    }

    private ProductId productWithStock(String sku, String name, int units) {
        var product = Product.create(new Sku(sku), name, null, "Computers", Money.of("10"),
                Instant.parse("2026-12-14T10:00:00Z"));
        products.save(product);
        stock.register(product.id(), new StockLevel(units));
        return product.id();
    }

    private int units(ProductId id) {
        return reader.findByProductId(id).orElseThrow().stock().units();
    }
}
