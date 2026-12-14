package com.ecommerce.application.ordering;

import com.ecommerce.domain.audit.AuditAction;
import com.ecommerce.domain.audit.AuditEntry;
import com.ecommerce.domain.audit.AuditLog;
import com.ecommerce.domain.audit.AuditTarget;
import com.ecommerce.domain.catalog.Product;
import com.ecommerce.domain.catalog.ProductRepository;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.identity.UserRepository;
import com.ecommerce.domain.inventory.InsufficientStockException;
import com.ecommerce.domain.inventory.StockRepository;
import com.ecommerce.domain.ordering.DiscountPolicy;
import com.ecommerce.domain.ordering.Order;
import com.ecommerce.domain.ordering.OrderLine;
import com.ecommerce.domain.ordering.OrderOrigin;
import com.ecommerce.domain.ordering.OrderRepository;
import com.ecommerce.domain.ordering.ProductNotAvailableException;
import com.ecommerce.domain.shared.Quantity;
import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;

/**
 * Places an order in one transaction: prices the lines from the catalog, applies the discount
 * policy, takes the stock and stores the order. If any line lacks stock, nothing is kept.
 */
public class PlaceOrderHandler {

    private final ProductRepository products;
    private final StockRepository stock;
    private final OrderRepository orders;
    private final DiscountPolicy discountPolicy;
    private final AuditLog auditLog;
    private final Clock clock;
    private final OrderResults results;

    public PlaceOrderHandler(ProductRepository products, StockRepository stock, OrderRepository orders,
                             UserRepository users, DiscountPolicy discountPolicy, AuditLog auditLog, Clock clock) {
        this.products = products;
        this.stock = stock;
        this.orders = orders;
        this.discountPolicy = discountPolicy;
        this.auditLog = auditLog;
        this.clock = clock;
        this.results = new OrderResults(users);
    }

    @Transactional
    public OrderResult handle(PlaceOrderCommand command) {
        return place(command.requestedBy(), OrderOrigin.MANUAL, command.lines());
    }

    /** Shared with {@link PlaceRandomOrderHandler}; runs in the caller's transaction. */
    OrderResult place(UserId customerId, OrderOrigin origin, List<PlaceOrderCommand.Line> requested) {
        var lines = requested.stream().map(this::priced).toList();
        var now = clock.instant();
        // Two simultaneous orders of one customer may both miss each other here; accepted
        // rather than locking the customer (docs/requirements.md).
        var earlierOrders = orders.countPlacedSince(customerId, discountPolicy.frequentCustomerSince(now));
        // Validates everything before any stock is taken.
        var order = Order.create(customerId, origin, lines, discountPolicy.discountsFor(now, origin, earlierOrders),
                now);
        takeStock(order);
        orders.add(order);
        auditLog.record(AuditEntry.of(now, customerId, AuditAction.ORDER_PLACED, AuditTarget.order(order.id()),
                Map.of("origin", origin.name(),
                        "lines", String.valueOf(order.lines().size()),
                        "discountPercentage", String.valueOf(order.discountPercentage().value()),
                        "total", order.total().toString())));
        return results.of(order);
    }

    /** SKU, name and price are the catalog's at this moment; an inactive product cannot be sold. */
    private OrderLine priced(PlaceOrderCommand.Line line) {
        var product = products.findById(line.productId())
                .filter(Product::isActive)
                .orElseThrow(() -> new ProductNotAvailableException(line.productId()));
        return new OrderLine(product.id(), product.sku(), product.name(), new Quantity(line.quantity()),
                product.price());
    }

    /**
     * Always in product id order, so two orders that share products lock their rows in the
     * same order and never wait on each other (ADR 0004). A failed line rolls back the others.
     */
    private void takeStock(Order order) {
        order.lines().stream()
                .sorted(Comparator.comparing(line -> line.productId().value()))
                .forEach(line -> {
                    if (!stock.decrease(line.productId(), line.quantity())) {
                        throw new InsufficientStockException(line.productId());
                    }
                });
    }
}
