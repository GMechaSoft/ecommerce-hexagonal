package com.ecommerce.composition.identity;

import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * {@code app.bootstrap.admin.*}: the first administrator, created at startup when none exists.
 * Leave email and password empty to skip it.
 */
@ConfigurationProperties("app.bootstrap.admin")
record BootstrapAdminProperties(@Nullable String email, @Nullable String password,
                                @DefaultValue("Administrator") String fullName) {

    boolean isConfigured() {
        return hasText(email) || hasText(password);
    }

    private static boolean hasText(@Nullable String value) {
        return value != null && !value.isBlank();
    }
}
