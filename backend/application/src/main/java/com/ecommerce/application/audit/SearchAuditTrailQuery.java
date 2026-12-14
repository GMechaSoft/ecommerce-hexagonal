package com.ecommerce.application.audit;

import com.ecommerce.domain.audit.AuditSearchCriteria;
import com.ecommerce.domain.shared.PageRequest;
import com.ecommerce.domain.shared.Preconditions;

public record SearchAuditTrailQuery(AuditSearchCriteria criteria, PageRequest pageRequest) {

    public SearchAuditTrailQuery {
        Preconditions.requireValue(criteria, "criteria");
        Preconditions.requireValue(pageRequest, "pageRequest");
    }
}
