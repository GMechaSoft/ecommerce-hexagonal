package com.ecommerce.application.ordering;

import com.ecommerce.application.support.InMemoryUserRepository;
import com.ecommerce.domain.catalog.Product;
import com.ecommerce.domain.catalog.Sku;
import com.ecommerce.domain.identity.Email;
import com.ecommerce.domain.identity.PasswordHash;
import com.ecommerce.domain.identity.Role;
import com.ecommerce.domain.identity.User;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.ordering.DiscountPolicy;
import com.ecommerce.domain.ordering.DiscountSettings;
import com.ecommerce.domain.ordering.Order;
import com.ecommerce.domain.ordering.OrderLine;
import com.ecommerce.domain.ordering.OrderOrigin;
import com.ecommerce.domain.shared.Money;
import com.ecommerce.domain.shared.Percentage;
import com.ecommerce.domain.shared.Quantity;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

final class OrderingFixtures {

    /** Inside the promotion dates below. */
    static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");
    static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    static final User CUSTOMER_USER = customer("ana@example.com", "Ana Pérez");
    static final UserId CUSTOMER = CUSTOMER_USER.id();

    /** 10 % in December 2026, 50 % for random orders, 5 % from 3 orders in 30 days. */
    static final DiscountPolicy POLICY = new DiscountPolicy(new DiscountSettings(LocalDate.parse("2026-12-01"),
            LocalDate.parse("2026-12-31"), ZoneId.of("America/Bogota"), new Percentage(10), new Percentage(50),
            new Percentage(5), 3, 30));

    private OrderingFixtures() {
    }

    static User customer(String email, String fullName) {
        return User.create(new Email(email), fullName, new PasswordHash("hashed"), Role.CUSTOMER, NOW);
    }

    /** A user repository that knows the given users. */
    static InMemoryUserRepository users(User... users) {
        var repository = new InMemoryUserRepository();
        for (var user : users) {
            repository.add(user);
        }
        return repository;
    }

    static Product product(String sku, String price) {
        return Product.create(new Sku(sku), "Product " + sku, null, "Computers", Money.of(price), NOW);
    }

    /** An order without discount, placed by the customer at the given time. */
    static Order pastOrder(UserId customer, Product product, Instant placedAt) {
        return Order.create(customer, OrderOrigin.MANUAL,
                List.of(new OrderLine(product.id(), product.sku(), product.name(), new Quantity(1), product.price())),
                List.of(), placedAt);
    }
}
