package com.ecommerce.composition.ordering;

import com.ecommerce.application.ordering.GetOrderHandler;
import com.ecommerce.application.ordering.ListOrdersHandler;
import com.ecommerce.application.ordering.PlaceOrderHandler;
import com.ecommerce.application.ordering.PlaceRandomOrderHandler;
import com.ecommerce.domain.audit.AuditLog;
import com.ecommerce.domain.catalog.ProductRepository;
import com.ecommerce.domain.identity.UserRepository;
import com.ecommerce.domain.inventory.StockRepository;
import com.ecommerce.domain.ordering.DiscountPolicy;
import com.ecommerce.domain.ordering.OrderRepository;
import com.ecommerce.domain.ordering.OrderableProductReader;
import com.ecommerce.persistence.ordering.JpaOrderRepository;
import com.ecommerce.persistence.ordering.JpaOrderableProductReader;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.util.concurrent.ThreadLocalRandom;
import java.util.random.RandomGenerator;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/** Wires the ordering feature; every bean is declared by its port (ADR 0007). */
@AutoConfiguration
@EnableConfigurationProperties(DiscountProperties.class)
class OrderingConfiguration {

    @Bean
    OrderRepository orderRepository(EntityManager entityManager) {
        return new JpaOrderRepository(entityManager);
    }

    @Bean
    OrderableProductReader orderableProductReader(EntityManager entityManager) {
        return new JpaOrderableProductReader(entityManager);
    }

    /** Built at startup, so invalid discount settings stop the application. */
    @Bean
    DiscountPolicy discountPolicy(DiscountProperties properties) {
        return new DiscountPolicy(properties.toSettings());
    }

    /**
     * Shared by every request thread, so each call asks for the current thread's generator:
     * a {@link ThreadLocalRandom} kept in a field would be used from threads it does not
     * belong to.
     */
    @Bean
    RandomGenerator orderRandom() {
        return () -> ThreadLocalRandom.current().nextLong();
    }

    @Bean
    PlaceOrderHandler placeOrderHandler(ProductRepository products, StockRepository stock, OrderRepository orders,
                                        UserRepository users, DiscountPolicy discountPolicy, AuditLog auditLog,
                                        Clock clock) {
        return new PlaceOrderHandler(products, stock, orders, users, discountPolicy, auditLog, clock);
    }

    @Bean
    PlaceRandomOrderHandler placeRandomOrderHandler(OrderableProductReader reader, PlaceOrderHandler placeOrder,
                                                    RandomGenerator orderRandom) {
        return new PlaceRandomOrderHandler(reader, placeOrder, orderRandom);
    }

    @Bean
    GetOrderHandler getOrderHandler(OrderRepository orders, UserRepository users) {
        return new GetOrderHandler(orders, users);
    }

    @Bean
    ListOrdersHandler listOrdersHandler(OrderRepository orders, UserRepository users) {
        return new ListOrdersHandler(orders, users);
    }
}
