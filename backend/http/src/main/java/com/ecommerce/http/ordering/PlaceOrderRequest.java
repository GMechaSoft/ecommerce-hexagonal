package com.ecommerce.http.ordering;

import com.ecommerce.domain.ordering.Order;
import com.ecommerce.domain.ordering.OrderLine;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/** Body of a manual order. The domain checks again, and also rejects repeated products. */
record PlaceOrderRequest(@NotEmpty @Size(max = Order.MAX_LINES) List<@NotNull @Valid Line> lines) {

    record Line(@NotNull UUID productId, @NotNull @Positive @Max(OrderLine.MAX_QUANTITY) Integer quantity) {
    }
}
