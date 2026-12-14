package com.ecommerce.http.shared;

import com.ecommerce.domain.identity.UserId;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;

/** Who is calling: the token's subject, which the issuer sets to the user id, and their role. */
public final class AuthenticatedUser {

    private static final String ADMIN_AUTHORITY = "ROLE_ADMIN";

    private AuthenticatedUser() {
    }

    public static UserId id(Jwt jwt) {
        var subject = jwt.getSubject();
        if (subject == null) {
            throw new IllegalStateException("The token has no subject");
        }
        return UserId.of(subject);
    }

    /** For public endpoints: {@code null} means an anonymous caller. */
    public static boolean isAdmin(@Nullable Authentication authentication) {
        return authentication != null && authentication.isAuthenticated()
                && authentication.getAuthorities().stream().anyMatch(a -> ADMIN_AUTHORITY.equals(a.getAuthority()));
    }
}
