package com.ecommerce.application.identity;

import java.time.Instant;

/** A signed access token and the moment it stops being accepted. */
public record IssuedToken(String value, Instant expiresAt) {

    @Override
    public String toString() {
        return "IssuedToken[value=****, expiresAt=" + expiresAt + "]";
    }
}
