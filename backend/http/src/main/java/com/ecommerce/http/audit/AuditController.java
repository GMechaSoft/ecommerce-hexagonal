package com.ecommerce.http.audit;

import com.ecommerce.application.audit.AuditRecordResult;
import com.ecommerce.application.audit.SearchAuditTrailHandler;
import com.ecommerce.application.audit.SearchAuditTrailQuery;
import com.ecommerce.domain.audit.AuditAction;
import com.ecommerce.domain.audit.AuditSearchCriteria;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.shared.Page;
import com.ecommerce.domain.shared.PageRequest;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The audit log, only for {@code ADMIN} (see the security chain). */
@RestController
@RequestMapping("/api/audit")
class AuditController {

    private final SearchAuditTrailHandler searchAuditTrail;

    AuditController(SearchAuditTrailHandler searchAuditTrail) {
        this.searchAuditTrail = searchAuditTrail;
    }

    /**
     * Every filter is optional. {@code from} and {@code to} are ISO-8601 instants, such as
     * {@code 2026-12-14T00:00:00Z}; {@code from} is included and {@code to} is not.
     */
    @GetMapping
    Page<AuditRecordResult> search(@RequestParam(required = false) @Nullable UUID actorId,
                                   @RequestParam(required = false) @Nullable AuditAction action,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                                   @Nullable Instant from,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                                   @Nullable Instant to,
                                   @RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "20") int size) {
        var criteria = new AuditSearchCriteria(actorId == null ? null : new UserId(actorId), action, from, to);
        return searchAuditTrail.handle(new SearchAuditTrailQuery(criteria, new PageRequest(page, size)));
    }
}
