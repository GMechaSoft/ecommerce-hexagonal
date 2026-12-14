package com.ecommerce.application.ordering;

import static com.ecommerce.application.ordering.OrderingFixtures.CLOCK;
import static com.ecommerce.application.ordering.OrderingFixtures.CUSTOMER;
import static com.ecommerce.application.ordering.OrderingFixtures.CUSTOMER_USER;
import static com.ecommerce.application.ordering.OrderingFixtures.POLICY;
import static com.ecommerce.application.ordering.OrderingFixtures.product;
import static com.ecommerce.application.ordering.OrderingFixtures.users;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.ecommerce.application.support.InMemoryProductRepository;
import com.ecommerce.application.support.InMemoryStock;
import com.ecommerce.application.support.RecordingAuditLog;
import com.ecommerce.domain.catalog.Product;
import com.ecommerce.domain.inventory.StockLevel;
import com.ecommerce.domain.ordering.DiscountRule;
import com.ecommerce.domain.ordering.NoProductsAvailableException;
import com.ecommerce.domain.ordering.OrderOrigin;
import com.ecommerce.domain.ordering.OrderableProduct;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;

class PlaceRandomOrderHandlerTest {

    private final InMemoryProductRepository products = new InMemoryProductRepository();
    private final InMemoryStock stock = new InMemoryStock();
    private final List<OrderableProduct> available = new ArrayList<>();
    private final List<Integer> requestedCounts = new ArrayList<>();
    private final ScriptedRandom random = new ScriptedRandom();
    private final PlaceRandomOrderHandler handler = new PlaceRandomOrderHandler(
            count -> {
                requestedCounts.add(count);
                return available.stream().limit(count).toList();
            },
            new PlaceOrderHandler(products, stock, new InMemoryOrders(), users(CUSTOMER_USER), POLICY,
                    new RecordingAuditLog(), CLOCK),
            random);

    @Test
    void choosesTheProductsAndQuantitiesAndGetsTheRandomOrderDiscount() {
        var laptop = available(product("LAP-1", "100.00"), 10);
        var mouse = available(product("MOU-1", "10.00"), 10);
        random.next(1, 2, 0); // 2 products, 3 laptops, 1 mouse

        var result = handler.handle(new PlaceRandomOrderCommand(CUSTOMER));

        assertThat(requestedCounts).containsExactly(2);
        assertThat(result.origin()).isEqualTo(OrderOrigin.RANDOM);
        assertThat(result.lines()).extracting(OrderResult.Line::productId, OrderResult.Line::quantity)
                .containsExactly(tuple(laptop.id(), 3),
                        tuple(mouse.id(), 1));
        assertThat(result.discounts()).extracting(OrderResult.Discount::rule)
                .containsExactly(DiscountRule.PROMOTION_PERIOD, DiscountRule.RANDOM_ORDER);
        assertThat(result.total()).isEqualByComparingTo("124.00");
    }

    @Test
    void neverAsksForMoreUnitsThanThereAre() {
        available(product("LAP-1", "100.00"), 1);
        random.next(0, 0);

        handler.handle(new PlaceRandomOrderCommand(CUSTOMER));

        assertThat(random.bounds).containsExactly(PlaceRandomOrderHandler.MAX_PRODUCTS, 1);
    }

    @Test
    void failsWhenNoProductIsAvailable() {
        random.next(2);

        assertThatThrownBy(() -> handler.handle(new PlaceRandomOrderCommand(CUSTOMER)))
                .isInstanceOf(NoProductsAvailableException.class);
    }

    private Product available(Product product, int units) {
        products.add(product);
        stock.register(product.id(), new StockLevel(units));
        available.add(new OrderableProduct(product.id(), new StockLevel(units)));
        return product;
    }

    /** Returns the scripted values of {@code nextInt(bound)} and remembers each bound. */
    private static final class ScriptedRandom implements RandomGenerator {

        private final Deque<Integer> values = new ArrayDeque<>();
        final List<Integer> bounds = new ArrayList<>();

        void next(int... scripted) {
            for (var value : scripted) {
                values.add(value);
            }
        }

        @Override
        public int nextInt(int bound) {
            bounds.add(bound);
            var value = values.pop();
            if (value >= bound) {
                throw new IllegalStateException(value + " is not below " + bound);
            }
            return value;
        }

        @Override
        public long nextLong() {
            throw new UnsupportedOperationException("the handler only asks for bounded ints");
        }
    }
}
