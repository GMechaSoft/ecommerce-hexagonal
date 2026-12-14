package com.ecommerce.http.identity;

import jakarta.validation.constraints.NotNull;

/** {@code Boolean}, not {@code boolean}: a missing value must fail, not become {@code false}. */
record ChangeUserStatusRequest(@NotNull Boolean enabled) {
}
