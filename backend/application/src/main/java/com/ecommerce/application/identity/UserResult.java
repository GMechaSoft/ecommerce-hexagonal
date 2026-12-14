package com.ecommerce.application.identity;

import com.ecommerce.domain.identity.Role;
import com.ecommerce.domain.identity.User;
import com.ecommerce.domain.identity.UserId;
import java.time.Instant;

/** A user as handlers return it: everything but the password hash. */
public record UserResult(UserId id, String email, String fullName, Role role, boolean enabled,
                         Instant createdAt) {

    public static UserResult from(User user) {
        return new UserResult(user.id(), user.email().value(), user.fullName(), user.role(),
                user.isEnabled(), user.createdAt());
    }
}
