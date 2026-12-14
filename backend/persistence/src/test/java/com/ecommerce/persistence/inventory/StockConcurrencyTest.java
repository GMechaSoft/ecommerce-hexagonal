package com.ecommerce.persistence.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.domain.catalog.Product;
import com.ecommerce.domain.catalog.ProductRepository;
import com.ecommerce.domain.catalog.Sku;
import com.ecommerce.domain.inventory.StockLevel;
import com.ecommerce.domain.inventory.StockReader;
import com.ecommerce.domain.inventory.StockRepository;
import com.ecommerce.domain.shared.Money;
import com.ecommerce.domain.shared.Quantity;
import com.ecommerce.persistence.AdaptersTestConfiguration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Concurrent sales of the last unit, each in its own committed transaction. The test is not
 * transactional, because other threads cannot see uncommitted rows, so it cleans up itself.
 */
@DataJpaTest
@Import(AdaptersTestConfiguration.class)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class StockConcurrencyTest {

    /** Below the size of the connection pool, so every buyer holds a connection at once. */
    private static final int BUYERS = 8;

    @Autowired
    private StockRepository stock;

    @Autowired
    private StockReader reader;

    @Autowired
    private ProductRepository products;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void onlyOneOfSeveralConcurrentBuyersGetsTheLastUnit() throws Exception {
        var transaction = new TransactionTemplate(transactionManager);
        var product = Product.create(new Sku("RACE-1"), "Last unit", null, "Computers", Money.of("10"),
                Instant.parse("2026-12-14T10:00:00Z"));
        transaction.executeWithoutResult(status -> {
            products.save(product);
            stock.register(product.id(), new StockLevel(1));
        });
        try {
            var start = new CountDownLatch(1);
            Callable<Boolean> buy = () -> {
                start.await();
                return transaction.execute(status -> stock.decrease(product.id(), new Quantity(1)));
            };

            var results = new ArrayList<Future<Boolean>>();
            try (var executor = Executors.newFixedThreadPool(BUYERS)) {
                for (var i = 0; i < BUYERS; i++) {
                    results.add(executor.submit(buy));
                }
                start.countDown();
                assertThat(successes(results)).isEqualTo(1);
            }

            assertThat(reader.findByProductId(product.id()).orElseThrow().stock().units()).isZero();
        } finally {
            jdbc.sql("DELETE FROM inventory_item WHERE product_id = ?").param(product.id().value()).update();
            jdbc.sql("DELETE FROM product WHERE id = ?").param(product.id().value()).update();
        }
    }

    private static long successes(List<Future<Boolean>> results) throws InterruptedException, ExecutionException,
            TimeoutException {
        var count = 0L;
        for (var result : results) {
            if (result.get(30, TimeUnit.SECONDS)) {
                count++;
            }
        }
        return count;
    }
}
