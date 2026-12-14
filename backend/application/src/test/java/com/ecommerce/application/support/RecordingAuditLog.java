package com.ecommerce.application.support;

import com.ecommerce.domain.audit.AuditEntry;
import com.ecommerce.domain.audit.AuditLog;
import java.util.ArrayList;
import java.util.List;

/** Fake audit log for handler tests; remembers which method recorded each entry. */
public final class RecordingAuditLog implements AuditLog {

    public final List<AuditEntry> inTransaction = new ArrayList<>();
    public final List<AuditEntry> independent = new ArrayList<>();

    @Override
    public void record(AuditEntry entry) {
        inTransaction.add(entry);
    }

    @Override
    public void recordIndependently(AuditEntry entry) {
        independent.add(entry);
    }
}
