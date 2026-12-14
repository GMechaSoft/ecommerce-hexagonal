package com.ecommerce.persistence.audit;

import com.ecommerce.domain.audit.AuditAction;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.ColumnTransformer;
import org.hibernate.annotations.Immutable;
import org.jspecify.annotations.Nullable;

/** Row of {@code audit_entry}. Immutable: Hibernate inserts it and never updates it. */
@Entity
@Immutable
@Table(name = "audit_entry")
class AuditEntryEntity {

    @Id
    UUID id;

    @Column(name = "occurred_at", nullable = false)
    Instant occurredAt;

    @Column(name = "actor_id")
    @Nullable UUID actorId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    AuditAction action;

    @Column(name = "target_type", length = 50)
    @Nullable String targetType;

    @Column(name = "target_id", length = 100)
    @Nullable String targetId;

    /** JSON text; the cast lets PostgreSQL store and validate it as {@code jsonb}. */
    @Column(columnDefinition = "jsonb")
    @ColumnTransformer(write = "?::jsonb")
    @Nullable String details;

    protected AuditEntryEntity() {
    }
}
