package com.ecommerce.http.catalog;

import jakarta.validation.constraints.NotNull;

/** {@code Boolean}, not {@code boolean}: a missing value must fail, not become {@code false}. */
record ChangeProductStatusRequest(@NotNull Boolean active) {
}
