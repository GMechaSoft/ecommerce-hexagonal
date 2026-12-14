package com.ecommerce.application.identity;

import java.time.Instant;

/** A successful login: the bearer token, when it expires, and who signed in. */
public record LoginResult(String accessToken, String tokenType, Instant expiresAt, UserResult user) {

    public static LoginResult bearer(IssuedToken token, UserResult user) {
        return new LoginResult(token.value(), "Bearer", token.expiresAt(), user);
    }

    @Override
    public String toString() {
        return "LoginResult[accessToken=****, expiresAt=" + expiresAt + ", user=" + user.id() + "]";
    }
}
