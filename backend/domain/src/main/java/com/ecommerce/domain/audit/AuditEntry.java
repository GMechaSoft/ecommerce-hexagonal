package com.ecommerce.domain.audit;

import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.shared.Preconditions;
import java.time.Instant;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * One audited business action (ADR 0009).
 *
 * @param actor   who acted; {@code null} only when no user is identified, such as a failed
 *                login or the startup bootstrap
 * @param target  what the action was performed on; {@code null} if nothing in particular
 * @param details extra facts, kept sorted by key; never passwords, tokens or data that is
 *                not needed
 */
public record AuditEntry(UUID id, Instant occurredAt, @Nullable UserId actor, AuditAction action,
                         @Nullable AuditTarget target, Map<String, String> details) {

    public AuditEntry {
        Preconditions.requireValue(id, "id");
        Preconditions.requireValue(occurredAt, "occurredAt");
        Preconditions.requireValue(action, "action");
        details = Collections.unmodifiableSortedMap(new TreeMap<>(Preconditions.requireValue(details, "details")));
    }

    public static AuditEntry of(Instant now, @Nullable UserId actor, AuditAction action,
                                @Nullable AuditTarget target) {
        return new AuditEntry(UUID.randomUUID(), now, actor, action, target, Map.of());
    }

    public static AuditEntry of(Instant now, @Nullable UserId actor, AuditAction action,
                                @Nullable AuditTarget target, Map<String, String> details) {
        return new AuditEntry(UUID.randomUUID(), now, actor, action, target, details);
    }
}
