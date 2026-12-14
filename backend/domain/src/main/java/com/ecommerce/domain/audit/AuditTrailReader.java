package com.ecommerce.domain.audit;

import com.ecommerce.domain.shared.Page;
import com.ecommerce.domain.shared.PageRequest;

/** Read port of the audit log (ADR 0009, ADR 0005). */
public interface AuditTrailReader {

    /** Matching entries, most recent first. */
    Page<AuditRecord> search(AuditSearchCriteria criteria, PageRequest pageRequest);
}
