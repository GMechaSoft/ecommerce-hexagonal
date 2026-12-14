package com.ecommerce.domain.identity;

import com.ecommerce.domain.shared.Preconditions;

/**
 * An encoded password, never the raw one: the type keeps a raw password from being stored by
 * mistake. Encoding and matching belong to the {@code PasswordHasher} port.
 */
public record PasswordHash(String value) {

    public PasswordHash {
        Preconditions.requireText(value, "passwordHash");
    }

    /** Keeps the hash out of logs and exception messages. */
    @Override
    public String toString() {
        return "PasswordHash[****]";
    }
}
