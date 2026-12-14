package com.ecommerce.application.ordering;

import com.ecommerce.domain.ordering.NoProductsAvailableException;
import com.ecommerce.domain.ordering.OrderOrigin;
import com.ecommerce.domain.ordering.OrderableProduct;
import com.ecommerce.domain.ordering.OrderableProductReader;
import java.util.random.RandomGenerator;
import org.springframework.transaction.annotation.Transactional;

/**
 * The system chooses the products and quantities: between 1 and {@link #MAX_PRODUCTS} products
 * with stock, and between 1 and {@link #MAX_UNITS} units of each, never more than there are.
 * Then the order follows the same path as a manual one, with the random-order discount.
 */
public class PlaceRandomOrderHandler {

    public static final int MAX_PRODUCTS = 3;
    public static final int MAX_UNITS = 3;

    private final OrderableProductReader reader;
    private final PlaceOrderHandler placeOrder;
    private final RandomGenerator random;

    public PlaceRandomOrderHandler(OrderableProductReader reader, PlaceOrderHandler placeOrder,
                                   RandomGenerator random) {
        this.reader = reader;
        this.placeOrder = placeOrder;
        this.random = random;
    }

    /**
     * The stock read here may be gone when it is taken; the order then fails with 422 like any
     * other, and the customer can ask again.
     */
    @Transactional
    public OrderResult handle(PlaceRandomOrderCommand command) {
        var candidates = reader.pickRandom(1 + random.nextInt(MAX_PRODUCTS));
        if (candidates.isEmpty()) {
            throw new NoProductsAvailableException();
        }
        var lines = candidates.stream().map(this::line).toList();
        return placeOrder.place(command.requestedBy(), OrderOrigin.RANDOM, lines);
    }

    private PlaceOrderCommand.Line line(OrderableProduct candidate) {
        var units = 1 + random.nextInt(Math.min(candidate.stock().units(), MAX_UNITS));
        return new PlaceOrderCommand.Line(candidate.productId(), units);
    }
}
