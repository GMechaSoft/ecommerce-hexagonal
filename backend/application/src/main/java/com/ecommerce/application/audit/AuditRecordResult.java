package com.ecommerce.application.audit;

import com.ecommerce.domain.audit.AuditAction;
import com.ecommerce.domain.audit.AuditRecord;
import com.ecommerce.domain.identity.UserId;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** An audit entry as handlers return it; the target is flattened into its type and id. */
public record AuditRecordResult(UUID id, Instant occurredAt, @Nullable UserId actorId, @Nullable String actorEmail,
                                AuditAction action, @Nullable String targetType, @Nullable String targetId,
                                Map<String, String> details) {

    static AuditRecordResult from(AuditRecord record) {
        var actorEmail = record.actorEmail();
        var target = record.target();
        return new AuditRecordResult(record.id(), record.occurredAt(), record.actor(),
                actorEmail == null ? null : actorEmail.value(), record.action(),
                target == null ? null : target.type(), target == null ? null : target.id(), record.details());
    }
}
