package com.ecommerce.application.audit;

import com.ecommerce.domain.audit.AuditTrailReader;
import com.ecommerce.domain.shared.Page;
import org.springframework.transaction.annotation.Transactional;

/** Reading the log is not audited itself: it changes nothing (ADR 0009). */
public class SearchAuditTrailHandler {

    private final AuditTrailReader reader;

    public SearchAuditTrailHandler(AuditTrailReader reader) {
        this.reader = reader;
    }

    @Transactional(readOnly = true)
    public Page<AuditRecordResult> handle(SearchAuditTrailQuery query) {
        return reader.search(query.criteria(), query.pageRequest()).map(AuditRecordResult::from);
    }
}
