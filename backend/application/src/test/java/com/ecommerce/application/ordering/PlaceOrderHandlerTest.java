package com.ecommerce.application.ordering;

import static com.ecommerce.application.ordering.OrderingFixtures.CLOCK;
import static com.ecommerce.application.ordering.OrderingFixtures.CUSTOMER;
import static com.ecommerce.application.ordering.OrderingFixtures.CUSTOMER_USER;
import static com.ecommerce.application.ordering.OrderingFixtures.NOW;
import static com.ecommerce.application.ordering.OrderingFixtures.POLICY;
import static com.ecommerce.application.ordering.OrderingFixtures.pastOrder;
import static com.ecommerce.application.ordering.OrderingFixtures.product;
import static com.ecommerce.application.ordering.OrderingFixtures.users;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.ecommerce.application.support.InMemoryProductRepository;
import com.ecommerce.application.support.InMemoryStock;
import com.ecommerce.application.support.RecordingAuditLog;
import com.ecommerce.domain.audit.AuditAction;
import com.ecommerce.domain.audit.AuditTarget;
import com.ecommerce.domain.catalog.Product;
import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.inventory.InsufficientStockException;
import com.ecommerce.domain.inventory.StockLevel;
import com.ecommerce.domain.inventory.StockRepository;
import com.ecommerce.domain.ordering.DiscountRule;
import com.ecommerce.domain.ordering.OrderOrigin;
import com.ecommerce.domain.ordering.ProductNotAvailableException;
import com.ecommerce.domain.shared.DomainValidationException;
import com.ecommerce.domain.shared.Quantity;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PlaceOrderHandlerTest {

    private final InMemoryProductRepository products = new InMemoryProductRepository();
    private final InMemoryStock stock = new InMemoryStock();
    private final InMemoryOrders orders = new InMemoryOrders();
    private final RecordingAuditLog auditLog = new RecordingAuditLog();
    private final List<ProductId> decreased = new ArrayList<>();
    private final PlaceOrderHandler handler = new PlaceOrderHandler(products, recordingDecreases(), orders,
            users(CUSTOMER_USER), POLICY, auditLog, CLOCK);

    private final Product laptop = inStock(product("LAP-1", "1000.00"), 5);
    private final Product mouse = inStock(product("MOU-1", "20.50"), 5);

    @Test
    void pricesTheLinesFromTheCatalogAndTakesTheStock() {
        var result = handler.handle(command(line(laptop, 1), line(mouse, 2)));

        assertThat(result.lines()).extracting(OrderResult.Line::unitPrice)
                .containsExactly(new BigDecimal("1000.00"), new BigDecimal("20.50"));
        assertThat(result.lines()).extracting(OrderResult.Line::sku, OrderResult.Line::name)
                .containsExactly(tuple("LAP-1", "Product LAP-1"), tuple("MOU-1", "Product MOU-1"));
        assertThat(result.customer()).isEqualTo(new OrderResult.Customer(CUSTOMER, "ana@example.com", "Ana Pérez"));
        assertThat(result.subtotal()).isEqualByComparingTo("1041.00");
        assertThat(result.origin()).isEqualTo(OrderOrigin.MANUAL);
        assertThat(stock.units(laptop.id())).isEqualTo(4);
        assertThat(stock.units(mouse.id())).isEqualTo(3);
        assertThat(orders.findById(result.id())).isPresent();
    }

    @Test
    void appliesThePromotionDiscount() {
        var result = handler.handle(command(line(laptop, 1)));

        assertThat(result.discounts()).containsExactly(new OrderResult.Discount(DiscountRule.PROMOTION_PERIOD, 10));
        assertThat(result.discountAmount()).isEqualByComparingTo("100.00");
        assertThat(result.total()).isEqualByComparingTo("900.00");
    }

    @Test
    void aCustomerWithThreeRecentOrdersGetsTheFrequentCustomerDiscount() {
        orders.add(pastOrder(CUSTOMER, mouse, NOW.minus(Duration.ofDays(1))));
        orders.add(pastOrder(CUSTOMER, mouse, NOW.minus(Duration.ofDays(10))));
        orders.add(pastOrder(CUSTOMER, mouse, NOW.minus(Duration.ofDays(29))));

        var result = handler.handle(command(line(laptop, 1)));

        assertThat(result.discountPercentage()).isEqualTo(15);
        assertThat(result.discounts()).extracting(OrderResult.Discount::rule).contains(DiscountRule.FREQUENT_CUSTOMER);
    }

    @Test
    void ordersOlderThanTheWindowDoNotCount() {
        orders.add(pastOrder(CUSTOMER, mouse, NOW.minus(Duration.ofDays(1))));
        orders.add(pastOrder(CUSTOMER, mouse, NOW.minus(Duration.ofDays(2))));
        orders.add(pastOrder(CUSTOMER, mouse, NOW.minus(Duration.ofDays(31))));

        var result = handler.handle(command(line(laptop, 1)));

        assertThat(result.discountPercentage()).isEqualTo(10);
    }

    @Test
    void takesTheStockInProductIdOrder() {
        var products = List.of(laptop, mouse, inStock(product("KEY-1", "30"), 5));

        handler.handle(command(products.stream().map(product -> line(product, 1)).toArray(PlaceOrderCommand.Line[]::new)));

        assertThat(decreased).isSortedAccordingTo(Comparator.comparing(ProductId::value)).hasSize(3);
    }

    @Test
    void auditsTheOrder() {
        var result = handler.handle(command(line(laptop, 1)));

        assertThat(auditLog.inTransaction).singleElement().satisfies(entry -> {
            assertThat(entry.action()).isEqualTo(AuditAction.ORDER_PLACED);
            assertThat(entry.actor()).isEqualTo(CUSTOMER);
            assertThat(entry.target()).isEqualTo(AuditTarget.order(result.id()));
            assertThat(entry.details()).isEqualTo(Map.of("origin", "MANUAL", "lines", "1",
                    "discountPercentage", "10", "total", "900.00"));
        });
    }

    @Test
    void rejectsAnInactiveProductWithoutTakingStock() {
        mouse.deactivate();

        assertThatThrownBy(() -> handler.handle(command(line(laptop, 1), line(mouse, 1))))
                .isInstanceOf(ProductNotAvailableException.class);
        assertThat(stock.units(laptop.id())).isEqualTo(5);
        assertNothingStored();
    }

    @Test
    void rejectsAnUnknownProduct() {
        var unknown = new PlaceOrderCommand.Line(ProductId.newId(), 1);

        assertThatThrownBy(() -> handler.handle(new PlaceOrderCommand(CUSTOMER, List.of(unknown))))
                .isInstanceOf(ProductNotAvailableException.class);
        assertNothingStored();
    }

    @Test
    void rejectsARepeatedProductWithoutTakingStock() {
        assertThatThrownBy(() -> handler.handle(command(line(laptop, 1), line(laptop, 2))))
                .isInstanceOf(DomainValidationException.class);
        assertThat(stock.units(laptop.id())).isEqualTo(5);
        assertNothingStored();
    }

    /** The fake has no transaction: rolling back the other lines is checked against the database. */
    @Test
    void rejectsALineWithoutEnoughStock() {
        assertThatThrownBy(() -> handler.handle(command(line(laptop, 1), line(mouse, 6))))
                .isInstanceOf(InsufficientStockException.class);
        assertNothingStored();
    }

    @Test
    void rejectsAZeroQuantity() {
        assertThatThrownBy(() -> handler.handle(command(line(laptop, 0))))
                .isInstanceOf(DomainValidationException.class);
    }

    private void assertNothingStored() {
        assertThat(orders.orders).isEmpty();
        assertThat(auditLog.inTransaction).isEmpty();
    }

    private Product inStock(Product product, int units) {
        products.add(product);
        stock.register(product.id(), new StockLevel(units));
        return product;
    }

    private StockRepository recordingDecreases() {
        return new StockRepository() {
            @Override
            public void register(ProductId productId, StockLevel initial) {
                stock.register(productId, initial);
            }

            @Override
            public boolean increase(ProductId productId, Quantity quantity) {
                return stock.increase(productId, quantity);
            }

            @Override
            public boolean decrease(ProductId productId, Quantity quantity) {
                decreased.add(productId);
                return stock.decrease(productId, quantity);
            }
        };
    }

    private static PlaceOrderCommand.Line line(Product product, int quantity) {
        return new PlaceOrderCommand.Line(product.id(), quantity);
    }

    private static PlaceOrderCommand command(PlaceOrderCommand.Line... lines) {
        return new PlaceOrderCommand(CUSTOMER, List.of(lines));
    }
}
