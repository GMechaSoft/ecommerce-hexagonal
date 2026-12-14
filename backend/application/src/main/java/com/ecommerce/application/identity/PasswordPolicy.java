package com.ecommerce.application.identity;

import com.ecommerce.domain.shared.DomainValidationException;
import java.nio.charset.StandardCharsets;
import org.jspecify.annotations.Nullable;

/**
 * Rules for a new password. The upper limit is in bytes because BCrypt ignores everything
 * after the 72nd byte: a longer password would be accepted but only partly checked.
 */
final class PasswordPolicy {

    static final int MIN_LENGTH = 8;
    static final int MAX_BYTES = 72;

    private PasswordPolicy() {
    }

    static String requireValid(@Nullable String rawPassword) {
        if (rawPassword == null || rawPassword.isBlank()) {
            throw new DomainValidationException("password is required");
        }
        if (rawPassword.length() < MIN_LENGTH) {
            throw new DomainValidationException("password must be at least " + MIN_LENGTH + " characters");
        }
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            throw new DomainValidationException("password must be at most " + MAX_BYTES + " bytes");
        }
        return rawPassword;
    }
}
