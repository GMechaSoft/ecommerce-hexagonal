package com.ecommerce.persistence.identity;

import com.ecommerce.domain.identity.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

/** Row of {@code app_user}. Never leaves this module (ADR 0004); {@link UserMapper} converts it. */
@Entity
@Table(name = "app_user")
class UserEntity {

    @Id
    UUID id;

    @Column(nullable = false, length = 254)
    String email;

    @Column(name = "full_name", nullable = false, length = 150)
    String fullName;

    @Column(name = "password_hash", nullable = false, length = 100)
    String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    Role role;

    @Column(nullable = false)
    boolean enabled;

    @Column(name = "created_at", nullable = false)
    Instant createdAt;

    /** Detects concurrent edits: the second writer gets a 409. */
    @Version
    @Column(nullable = false)
    long version;

    protected UserEntity() {
    }
}
