package com.ecommerce.persistence.audit;

import com.ecommerce.domain.audit.AuditAction;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Projection of an audit entry and its actor's email, without the details. */
record AuditRow(UUID id, Instant occurredAt, @Nullable UUID actorId, @Nullable String actorEmail, AuditAction action,
                @Nullable String targetType, @Nullable String targetId) {
}
