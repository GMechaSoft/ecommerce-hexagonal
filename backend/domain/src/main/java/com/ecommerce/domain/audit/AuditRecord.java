package com.ecommerce.domain.audit;

import com.ecommerce.domain.identity.Email;
import com.ecommerce.domain.identity.UserId;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Read model: an audit entry with the actor's email, so a person can tell who acted without a
 * second lookup.
 *
 * @param actor      {@code null} when no user was identified, such as a failed login
 * @param actorEmail {@code null} exactly when {@code actor} is
 */
public record AuditRecord(UUID id, Instant occurredAt, @Nullable UserId actor, @Nullable Email actorEmail,
                          AuditAction action, @Nullable AuditTarget target, Map<String, String> details) {

    public AuditRecord {
        details = Map.copyOf(details);
    }
}
