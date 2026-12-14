package com.ecommerce.domain.identity;

import com.ecommerce.domain.shared.Preconditions;
import java.time.Instant;

/**
 * A person who can sign in. Users are disabled, never deleted: the audit log keeps them as
 * actors. The role is fixed at creation.
 */
public final class User {

    public static final int MAX_FULL_NAME_LENGTH = 150;

    private final UserId id;
    private final Email email;
    private final String fullName;
    private final PasswordHash passwordHash;
    private final Role role;
    private boolean enabled;
    private final Instant createdAt;

    private User(UserId id, Email email, String fullName, PasswordHash passwordHash, Role role,
                 boolean enabled, Instant createdAt) {
        this.id = id;
        this.email = email;
        this.fullName = fullName;
        this.passwordHash = passwordHash;
        this.role = role;
        this.enabled = enabled;
        this.createdAt = createdAt;
    }

    /** A new, enabled user. Normalizes and validates every value. */
    public static User create(Email email, String fullName, PasswordHash passwordHash, Role role,
                              Instant now) {
        return new User(
                UserId.newId(),
                Preconditions.requireValue(email, "email"),
                Preconditions.requireText(fullName, "fullName", MAX_FULL_NAME_LENGTH),
                Preconditions.requireValue(passwordHash, "passwordHash"),
                Preconditions.requireValue(role, "role"),
                true,
                Preconditions.requireValue(now, "createdAt"));
    }

    /** Rebuilds a stored user without validating it again; only mappers call this. */
    public static User reconstitute(UserId id, Email email, String fullName, PasswordHash passwordHash,
                                    Role role, boolean enabled, Instant createdAt) {
        return new User(id, email, fullName, passwordHash, role, enabled, createdAt);
    }

    public void enable() {
        enabled = true;
    }

    public void disable() {
        enabled = false;
    }

    public UserId id() {
        return id;
    }

    public Email email() {
        return email;
    }

    public String fullName() {
        return fullName;
    }

    public PasswordHash passwordHash() {
        return passwordHash;
    }

    public Role role() {
        return role;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Instant createdAt() {
        return createdAt;
    }
}
