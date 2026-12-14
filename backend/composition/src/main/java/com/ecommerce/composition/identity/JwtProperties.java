package com.ecommerce.composition.identity;

import java.time.Duration;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * {@code app.jwt.*}. The secret has no default on purpose: without it the application does not
 * start, so it can never run with a key that is in the repository.
 *
 * @param secret     HS256 key, at least 32 bytes ({@code APP_JWT_SECRET})
 * @param issuer     value of the {@code iss} claim, checked when decoding
 * @param timeToLive how long a token is accepted
 */
@ConfigurationProperties("app.jwt")
record JwtProperties(@Nullable String secret, @DefaultValue("ecommerce") String issuer,
                     @DefaultValue("1h") Duration timeToLive) {

    String requiredSecret() {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("app.jwt.secret is required (APP_JWT_SECRET)");
        }
        return secret;
    }
}
