package com.ecommerce.http.catalog;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import org.jspecify.annotations.Nullable;

/** Body to replace a product's editable data; the SKU cannot change, so it is not here. */
record UpdateProductRequest(
        @NotBlank @Size(max = 150) String name,
        @Size(max = 2000) @Nullable String description,
        @NotBlank @Size(max = 60) String category,
        @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal price) {
}
