package com.ecommerce.application.identity;

import com.ecommerce.domain.audit.AuditEntry;
import com.ecommerce.domain.audit.AuditLog;
import java.util.ArrayList;
import java.util.List;

/** Fake audit log that remembers which method recorded each entry. */
final class RecordingAuditLog implements AuditLog {

    final List<AuditEntry> inTransaction = new ArrayList<>();
    final List<AuditEntry> independent = new ArrayList<>();

    @Override
    public void record(AuditEntry entry) {
        inTransaction.add(entry);
    }

    @Override
    public void recordIndependently(AuditEntry entry) {
        independent.add(entry);
    }
}
