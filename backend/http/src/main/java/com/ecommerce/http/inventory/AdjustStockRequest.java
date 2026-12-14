package com.ecommerce.http.inventory;

import com.ecommerce.domain.inventory.AdjustmentType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Body to add or remove units. */
record AdjustStockRequest(
        @NotNull AdjustmentType type,
        @NotNull @Positive @Max(1_000_000) Integer quantity) {
}
