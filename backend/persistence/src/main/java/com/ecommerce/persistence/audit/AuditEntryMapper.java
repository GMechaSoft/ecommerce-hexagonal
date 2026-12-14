package com.ecommerce.persistence.audit;

import com.ecommerce.domain.audit.AuditEntry;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/** Domain entry to row. Reading goes through {@link JpaAuditTrailReader}, which needs no way back. */
final class AuditEntryMapper {

    private AuditEntryMapper() {
    }

    static AuditEntryEntity toEntity(AuditEntry entry) {
        var entity = new AuditEntryEntity();
        entity.id = entry.id();
        entity.occurredAt = entry.occurredAt();
        entity.actorId = entry.actor() == null ? null : entry.actor().value();
        entity.action = entry.action();
        var target = entry.target();
        entity.targetType = target == null ? null : target.type();
        entity.targetId = target == null ? null : target.id();
        entity.details = toJson(entry.details());
        return entity;
    }

    /** A flat JSON object of strings, or {@code null} when there are no details (ADR 0006). */
    static @Nullable String toJson(Map<String, String> details) {
        if (details.isEmpty()) {
            return null;
        }
        var json = new StringBuilder("{");
        details.forEach((key, value) -> {
            if (json.length() > 1) {
                json.append(',');
            }
            appendString(json, key);
            json.append(':');
            appendString(json, value);
        });
        return json.append('}').toString();
    }

    /** Writes a JSON string literal, escaping what RFC 8259 requires. */
    private static void appendString(StringBuilder json, String value) {
        json.append('"');
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> json.append("\\\"");
                case '\\' -> json.append("\\\\");
                case '\n' -> json.append("\\n");
                case '\r' -> json.append("\\r");
                case '\t' -> json.append("\\t");
                default -> {
                    if (c < 0x20) {
                        json.append(String.format("\\u%04x", (int) c));
                    } else {
                        json.append(c);
                    }
                }
            }
        }
        json.append('"');
    }
}
