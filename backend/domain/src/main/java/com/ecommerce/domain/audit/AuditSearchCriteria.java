package com.ecommerce.domain.audit;

import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.shared.DomainValidationException;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

/**
 * Filters of the audit query (ADR 0009); each one is optional and they combine.
 *
 * @param from first instant included
 * @param to   first instant excluded, so consecutive ranges never overlap
 */
public record AuditSearchCriteria(@Nullable UserId actor, @Nullable AuditAction action, @Nullable Instant from,
                                  @Nullable Instant to) {

    public AuditSearchCriteria {
        if (from != null && to != null && !from.isBefore(to)) {
            throw new DomainValidationException("from must be before to");
        }
    }
}
