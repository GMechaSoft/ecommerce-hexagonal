package com.ecommerce.persistence.ordering;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.domain.catalog.Product;
import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.catalog.ProductRepository;
import com.ecommerce.domain.catalog.Sku;
import com.ecommerce.domain.inventory.StockLevel;
import com.ecommerce.domain.inventory.StockRepository;
import com.ecommerce.domain.ordering.OrderableProduct;
import com.ecommerce.domain.ordering.OrderableProductReader;
import com.ecommerce.domain.shared.Money;
import com.ecommerce.persistence.AdaptersTestConfiguration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@DataJpaTest
@Import(AdaptersTestConfiguration.class)
class JpaOrderableProductReaderTest {

    @Autowired
    private OrderableProductReader reader;

    @Autowired
    private ProductRepository products;

    @Autowired
    private StockRepository stock;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void picksOnlyActiveProductsWithStock() {
        // The database may hold products from other tests; this test needs only its own.
        jdbc.sql("UPDATE product SET active = FALSE").update();
        var available = product("AVA-1", true, 3);
        product("OUT-1", true, 0);
        product("OFF-1", false, 5);

        assertThat(reader.pickRandom(10)).containsExactly(new OrderableProduct(available, new StockLevel(3)));
    }

    @Test
    void returnsAtMostTheRequestedNumberOfDifferentProducts() {
        jdbc.sql("UPDATE product SET active = FALSE").update();
        product("AVA-1", true, 1);
        product("AVA-2", true, 1);
        product("AVA-3", true, 1);

        var picked = reader.pickRandom(2);

        assertThat(picked).hasSize(2).doesNotHaveDuplicates();
    }

    private ProductId product(String sku, boolean active, int units) {
        var product = Product.create(new Sku(sku), "Product " + sku, null, "Computers", Money.of("10"),
                Instant.parse("2026-12-14T10:00:00Z"));
        if (!active) {
            product.deactivate();
        }
        products.save(product);
        stock.register(product.id(), new StockLevel(units));
        return product.id();
    }
}
