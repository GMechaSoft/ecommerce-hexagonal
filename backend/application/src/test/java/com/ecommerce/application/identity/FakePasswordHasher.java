package com.ecommerce.application.identity;

import com.ecommerce.domain.identity.PasswordHash;

/** Reversible "hash" for tests; counts checks to verify the timing protection. */
final class FakePasswordHasher implements PasswordHasher {

    int checks;

    @Override
    public PasswordHash hash(String rawPassword) {
        return new PasswordHash("hashed:" + rawPassword);
    }

    @Override
    public boolean matches(String rawPassword, PasswordHash hash) {
        checks++;
        return hash.value().equals("hashed:" + rawPassword);
    }
}
