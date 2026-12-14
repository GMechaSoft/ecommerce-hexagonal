package com.ecommerce.application.identity;

import com.ecommerce.domain.identity.Email;
import com.ecommerce.domain.identity.PasswordHash;
import com.ecommerce.domain.identity.Role;
import com.ecommerce.domain.identity.User;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

final class Fixtures {

    static final Instant NOW = Instant.parse("2026-12-13T10:00:00Z");
    static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    static final String PASSWORD = "correct-horse";

    private Fixtures() {
    }

    static User user(String email, Role role) {
        return User.create(new Email(email), "Name of " + email, new PasswordHash("hashed:" + PASSWORD), role, NOW);
    }
}
