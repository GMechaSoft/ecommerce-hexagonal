package com.ecommerce.http.ordering;

import com.ecommerce.application.ordering.GetOrderHandler;
import com.ecommerce.application.ordering.GetOrderQuery;
import com.ecommerce.application.ordering.ListOrdersHandler;
import com.ecommerce.application.ordering.ListOrdersQuery;
import com.ecommerce.application.ordering.OrderResult;
import com.ecommerce.application.ordering.PlaceOrderCommand;
import com.ecommerce.application.ordering.PlaceOrderHandler;
import com.ecommerce.application.ordering.PlaceRandomOrderCommand;
import com.ecommerce.application.ordering.PlaceRandomOrderHandler;
import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.ordering.OrderId;
import com.ecommerce.domain.shared.Page;
import com.ecommerce.domain.shared.PageRequest;
import com.ecommerce.http.shared.AuthenticatedUser;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Orders. Only customers place them (see the security chain); a customer reads only their own,
 * an administrator reads them all.
 */
@RestController
@RequestMapping("/api/orders")
class OrderController {

    private final PlaceOrderHandler placeOrder;
    private final PlaceRandomOrderHandler placeRandomOrder;
    private final GetOrderHandler getOrder;
    private final ListOrdersHandler listOrders;

    OrderController(PlaceOrderHandler placeOrder, PlaceRandomOrderHandler placeRandomOrder, GetOrderHandler getOrder,
                    ListOrdersHandler listOrders) {
        this.placeOrder = placeOrder;
        this.placeRandomOrder = placeRandomOrder;
        this.getOrder = getOrder;
        this.listOrders = listOrders;
    }

    @PostMapping
    ResponseEntity<OrderResult> place(@Valid @RequestBody PlaceOrderRequest request, @AuthenticationPrincipal Jwt jwt) {
        var lines = request.lines().stream()
                .map(line -> new PlaceOrderCommand.Line(new ProductId(line.productId()), line.quantity()))
                .toList();
        return created(placeOrder.handle(new PlaceOrderCommand(AuthenticatedUser.id(jwt), lines)));
    }

    /** The system chooses the products and quantities; the order gets the random-order discount. */
    @PostMapping("/random")
    ResponseEntity<OrderResult> placeRandom(@AuthenticationPrincipal Jwt jwt) {
        return created(placeRandomOrder.handle(new PlaceRandomOrderCommand(AuthenticatedUser.id(jwt))));
    }

    @GetMapping
    Page<OrderResult> list(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
                           @AuthenticationPrincipal Jwt jwt, Authentication authentication) {
        return listOrders.handle(new ListOrdersQuery(AuthenticatedUser.id(jwt), AuthenticatedUser.isAdmin(authentication),
                new PageRequest(page, size)));
    }

    @GetMapping("/{id}")
    OrderResult get(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt, Authentication authentication) {
        return getOrder.handle(new GetOrderQuery(new OrderId(id), AuthenticatedUser.id(jwt),
                AuthenticatedUser.isAdmin(authentication)));
    }

    private static ResponseEntity<OrderResult> created(OrderResult order) {
        return ResponseEntity.created(URI.create("/api/orders/" + order.id())).body(order);
    }
}
