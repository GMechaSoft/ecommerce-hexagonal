package com.ecommerce.domain.audit;

/** Append-only record of business actions (ADR 0009). Implemented in {@code persistence}. */
public interface AuditLog {

    /**
     * Records the entry as part of the caller's transaction: if the action is rolled back, so
     * is its entry. Requires an active transaction.
     */
    void record(AuditEntry entry);

    /**
     * Records the entry in a transaction of its own, so it survives when the caller's
     * transaction rolls back. Only for audited failures, such as a failed login.
     */
    void recordIndependently(AuditEntry entry);
}
