package com.ecommerce.http.shared;

import com.ecommerce.domain.identity.UserId;
import org.springframework.security.oauth2.jwt.Jwt;

/** Who is calling: the token's subject, which the issuer sets to the user id. */
public final class AuthenticatedUser {

    private AuthenticatedUser() {
    }

    public static UserId id(Jwt jwt) {
        var subject = jwt.getSubject();
        if (subject == null) {
            throw new IllegalStateException("The token has no subject");
        }
        return UserId.of(subject);
    }
}
