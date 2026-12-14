package com.ecommerce.persistence.reporting;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.ecommerce.domain.catalog.Product;
import com.ecommerce.domain.catalog.ProductRepository;
import com.ecommerce.domain.catalog.Sku;
import com.ecommerce.domain.identity.Email;
import com.ecommerce.domain.identity.PasswordHash;
import com.ecommerce.domain.identity.Role;
import com.ecommerce.domain.identity.User;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.identity.UserRepository;
import com.ecommerce.domain.inventory.StockLevel;
import com.ecommerce.domain.inventory.StockRepository;
import com.ecommerce.domain.ordering.Order;
import com.ecommerce.domain.ordering.OrderLine;
import com.ecommerce.domain.ordering.OrderOrigin;
import com.ecommerce.domain.ordering.OrderRepository;
import com.ecommerce.domain.reporting.ActiveProduct;
import com.ecommerce.domain.reporting.SalesReportReader;
import com.ecommerce.domain.reporting.TopCustomer;
import com.ecommerce.domain.reporting.TopSellingProduct;
import com.ecommerce.domain.shared.Money;
import com.ecommerce.domain.shared.PageRequest;
import com.ecommerce.domain.shared.Quantity;
import com.ecommerce.persistence.AdaptersTestConfiguration;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

/** The report queries against PostgreSQL. Each test rolls back, so it only sees its own orders. */
@DataJpaTest
@Import(AdaptersTestConfiguration.class)
class JpaSalesReportReaderTest {

    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");

    @Autowired
    private SalesReportReader reader;

    @Autowired
    private ProductRepository products;

    @Autowired
    private StockRepository stock;

    @Autowired
    private UserRepository users;

    @Autowired
    private OrderRepository orders;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void listsActiveProductsWithTheirStockByName() {
        var mouse = product("MOU-1", "mouse", "20.00", 3);
        var keyboard = product("KEY-1", "Keyboard", "30.00", 0);
        var inactive = product("OFF-1", "Alarm", "5.00", 1);
        inactive.deactivate();
        products.save(inactive);
        flushAndClear();

        var page = reader.activeProducts(new PageRequest(0, PageRequest.MAX_SIZE));

        assertThat(page.items()).extracting(ActiveProduct::productId)
                .containsSubsequence(keyboard.id(), mouse.id())
                .doesNotContain(inactive.id());
        assertThat(page.items()).filteredOn(p -> p.productId().equals(mouse.id())).singleElement()
                .isEqualTo(new ActiveProduct(mouse.id(), new Sku("MOU-1"), "mouse", "Computers", Money.of("20.00"),
                        new StockLevel(3)));
    }

    @Test
    void ranksProductsByUnitsSoldThenRevenueThenSku() {
        var customer = customer("ana@example.com");
        var laptop = product("LAP-1", "Laptop", "1000.00", 100);
        var mouse = product("MOU-1", "Mouse", "20.00", 100);
        var cable = product("CAB-1", "Cable", "5.00", 100);
        var plug = product("PLG-1", "Plug", "5.00", 100);
        place(customer, Map.of(mouse, 3, laptop, 1));
        place(customer, Map.of(mouse, 2, cable, 4));
        place(customer, Map.of(laptop, 3, plug, 4));
        laptop.deactivate();
        products.save(laptop);
        flushAndClear();

        var top = reader.topSellingProducts(3);

        // Mouse 5, then laptop 4 (4000.00) before cable and plug with 4 (20.00 each, CAB < PLG).
        assertThat(top).extracting(TopSellingProduct::sku, TopSellingProduct::unitsSold, TopSellingProduct::orders,
                        TopSellingProduct::revenue, TopSellingProduct::active)
                .containsExactly(
                        tuple(new Sku("MOU-1"), 5L, 2L, new BigDecimal("100.00"), true),
                        tuple(new Sku("LAP-1"), 4L, 2L, new BigDecimal("4000.00"), false),
                        tuple(new Sku("CAB-1"), 4L, 1L, new BigDecimal("20.00"), true));
    }

    @Test
    void ranksCustomersByOrdersThenAmountSpentThenEmail() {
        var product = product("LAP-1", "Laptop", "10.00", 100);
        var ana = customer("ana@example.com");
        var bob = customer("bob@example.com");
        var cid = customer("cid@example.com");
        var dan = customer("dan@example.com");
        customer("eve@example.com");
        place(ana, Map.of(product, 1));
        place(ana, Map.of(product, 1));
        place(bob, Map.of(product, 1));
        place(bob, Map.of(product, 2));
        place(dan, Map.of(product, 1));
        place(cid, Map.of(product, 1));
        flushAndClear();

        var top = reader.topCustomers(5);

        assertThat(top).extracting(TopCustomer::email, TopCustomer::orders, TopCustomer::totalSpent)
                .containsExactly(
                        tuple(new Email("bob@example.com"), 2L, new BigDecimal("30.00")),
                        tuple(new Email("ana@example.com"), 2L, new BigDecimal("20.00")),
                        tuple(new Email("cid@example.com"), 1L, new BigDecimal("10.00")),
                        tuple(new Email("dan@example.com"), 1L, new BigDecimal("10.00")));
    }

    @Test
    void topsAreEmptyWithoutOrders() {
        assertThat(reader.topSellingProducts(5)).isEmpty();
        assertThat(reader.topCustomers(5)).isEmpty();
    }

    private Product product(String sku, String name, String price, int units) {
        var product = Product.create(new Sku(sku), name, null, "Computers", Money.of(price), NOW);
        products.save(product);
        stock.register(product.id(), new StockLevel(units));
        return product;
    }

    private UserId customer(String email) {
        var user = User.create(new Email(email), "Customer", new PasswordHash("{bcrypt}hash"), Role.CUSTOMER, NOW);
        users.save(user);
        return user.id();
    }

    private void place(UserId customer, Map<Product, Integer> quantities) {
        var lines = new LinkedHashMap<>(quantities).entrySet().stream()
                .map(e -> new OrderLine(e.getKey().id(), e.getKey().sku(), e.getKey().name(),
                        new Quantity(e.getValue()), e.getKey().price()))
                .toList();
        orders.add(Order.create(customer, OrderOrigin.MANUAL, List.copyOf(lines), List.of(), NOW));
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
