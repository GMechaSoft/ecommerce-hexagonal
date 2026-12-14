package com.ecommerce.persistence.ordering;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.domain.catalog.Product;
import com.ecommerce.domain.catalog.ProductRepository;
import com.ecommerce.domain.catalog.Sku;
import com.ecommerce.domain.identity.Email;
import com.ecommerce.domain.identity.PasswordHash;
import com.ecommerce.domain.identity.Role;
import com.ecommerce.domain.identity.User;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.identity.UserRepository;
import com.ecommerce.domain.ordering.AppliedDiscount;
import com.ecommerce.domain.ordering.DiscountRule;
import com.ecommerce.domain.ordering.Order;
import com.ecommerce.domain.ordering.OrderId;
import com.ecommerce.domain.ordering.OrderLine;
import com.ecommerce.domain.ordering.OrderOrigin;
import com.ecommerce.domain.ordering.OrderRepository;
import com.ecommerce.domain.shared.Money;
import com.ecommerce.domain.shared.PageRequest;
import com.ecommerce.domain.shared.Percentage;
import com.ecommerce.domain.shared.Quantity;
import com.ecommerce.persistence.AdaptersTestConfiguration;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import(AdaptersTestConfiguration.class)
class JpaOrderRepositoryTest {

    // PostgreSQL keeps microseconds; a value with nanoseconds would not survive the round trip.
    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00.123456Z");

    @Autowired
    private OrderRepository orders;

    @Autowired
    private UserRepository users;

    @Autowired
    private ProductRepository products;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void storesAndReadsBackAnOrderWithItsLinesAndDiscounts() {
        var customer = customer();
        var laptop = product("LAP-1", "1000.00");
        var mouse = product("MOU-1", "20.50");
        var order = Order.create(customer, OrderOrigin.RANDOM,
                List.of(line(mouse, 2), line(laptop, 1)),
                List.of(new AppliedDiscount(DiscountRule.PROMOTION_PERIOD, new Percentage(10)),
                        new AppliedDiscount(DiscountRule.RANDOM_ORDER, new Percentage(50))),
                NOW);

        orders.add(order);
        flushAndClear();

        assertThat(orders.findById(order.id())).get().usingRecursiveComparison().isEqualTo(order);
        assertThat(orders.findById(OrderId.newId())).isEmpty();
    }

    @Test
    void countsTheOrdersOfACustomerSinceAnInstant() {
        var customer = customer();
        var product = product("LAP-1", "10.00");
        place(customer, product, NOW.minus(Duration.ofDays(31)));
        place(customer, product, NOW.minus(Duration.ofDays(30)));
        place(customer, product, NOW.minus(Duration.ofDays(1)));
        place(customer(), product, NOW);
        flushAndClear();

        assertThat(orders.countPlacedSince(customer, NOW.minus(Duration.ofDays(30)))).isEqualTo(2);
    }

    @Test
    void listsOrdersMostRecentFirst() {
        var ana = customer();
        var bob = customer();
        var product = product("LAP-1", "10.00");
        var older = place(ana, product, NOW.minus(Duration.ofDays(2)));
        var newer = place(ana, product, NOW.minus(Duration.ofDays(1)));
        var bobs = place(bob, product, NOW);
        flushAndClear();

        var anas = orders.findByCustomer(ana, new PageRequest(0, 10));
        assertThat(anas.items()).extracting(Order::id).containsExactly(newer.id(), older.id());
        assertThat(anas.totalItems()).isEqualTo(2);
        assertThat(orders.findByCustomer(ana, new PageRequest(1, 1)).items()).extracting(Order::id)
                .containsExactly(older.id());

        var all = orders.findAll(new PageRequest(0, 10));
        assertThat(all.items()).extracting(Order::id).containsExactly(bobs.id(), newer.id(), older.id());
        assertThat(all.items().getFirst().lines()).hasSize(1);
    }

    private Order place(UserId customer, Product product, Instant placedAt) {
        var order = Order.create(customer, OrderOrigin.MANUAL,
                List.of(line(product, 1)), List.of(), placedAt);
        orders.add(order);
        return order;
    }

    private UserId customer() {
        var user = User.create(new Email("user-" + UserId.newId() + "@example.com"), "Customer",
                new PasswordHash("{bcrypt}hash"), Role.CUSTOMER, NOW);
        users.save(user);
        return user.id();
    }

    private Product product(String sku, String price) {
        var product = Product.create(new Sku(sku), "Product", null, "Computers", Money.of(price), NOW);
        products.save(product);
        return product;
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    private static OrderLine line(Product product, int quantity) {
        return new OrderLine(product.id(), product.sku(), product.name(), new Quantity(quantity), product.price());
    }
}
