package com.ecommerce.application.identity;

import com.ecommerce.domain.identity.PasswordHash;

/** Encodes and checks passwords. Implemented in {@code security}. */
public interface PasswordHasher {

    PasswordHash hash(String rawPassword);

    boolean matches(String rawPassword, PasswordHash hash);
}
