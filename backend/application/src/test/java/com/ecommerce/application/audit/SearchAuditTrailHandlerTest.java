package com.ecommerce.application.audit;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.domain.audit.AuditAction;
import com.ecommerce.domain.audit.AuditRecord;
import com.ecommerce.domain.audit.AuditSearchCriteria;
import com.ecommerce.domain.audit.AuditTarget;
import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.identity.Email;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.shared.Page;
import com.ecommerce.domain.shared.PageRequest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SearchAuditTrailHandlerTest {

    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");

    private final List<AuditSearchCriteria> received = new ArrayList<>();
    private final List<AuditRecord> records = new ArrayList<>();
    private final SearchAuditTrailHandler handler = new SearchAuditTrailHandler((criteria, pageRequest) -> {
        received.add(criteria);
        return Page.of(records, pageRequest, records.size());
    });

    @Test
    void passesTheFiltersAndFlattensTheTarget() {
        var admin = UserId.newId();
        var product = ProductId.newId();
        records.add(new AuditRecord(UUID.randomUUID(), NOW, admin, new Email("admin@example.com"),
                AuditAction.STOCK_ADJUSTED, AuditTarget.product(product), Map.of("quantity", "3")));
        var criteria = new AuditSearchCriteria(admin, AuditAction.STOCK_ADJUSTED, null, null);

        var page = handler.handle(new SearchAuditTrailQuery(criteria, new PageRequest(0, 20)));

        assertThat(received).containsExactly(criteria);
        assertThat(page.items()).singleElement().satisfies(result -> {
            assertThat(result.actorId()).isEqualTo(admin);
            assertThat(result.actorEmail()).isEqualTo("admin@example.com");
            assertThat(result.targetType()).isEqualTo("PRODUCT");
            assertThat(result.targetId()).isEqualTo(product.toString());
            assertThat(result.details()).containsEntry("quantity", "3");
        });
    }

    @Test
    void anEntryWithoutActorOrTargetKeepsThemNull() {
        records.add(new AuditRecord(UUID.randomUUID(), NOW, null, null, AuditAction.LOGIN_FAILED, null, Map.of()));

        var result = handler.handle(new SearchAuditTrailQuery(new AuditSearchCriteria(null, null, null, null),
                new PageRequest(0, 20))).items().getFirst();

        assertThat(result.actorId()).isNull();
        assertThat(result.actorEmail()).isNull();
        assertThat(result.targetType()).isNull();
        assertThat(result.details()).isEmpty();
    }
}
