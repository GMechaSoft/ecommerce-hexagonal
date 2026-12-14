package com.ecommerce.domain.audit;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.domain.shared.DomainValidationException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class AuditSearchCriteriaTest {

    private static final Instant T1 = Instant.parse("2026-12-14T00:00:00Z");
    private static final Instant T2 = Instant.parse("2026-12-15T00:00:00Z");

    @Test
    void everyFilterIsOptional() {
        assertThatCode(() -> new AuditSearchCriteria(null, null, null, null)).doesNotThrowAnyException();
        assertThatCode(() -> new AuditSearchCriteria(null, null, T1, null)).doesNotThrowAnyException();
        assertThatCode(() -> new AuditSearchCriteria(null, null, T1, T2)).doesNotThrowAnyException();
    }

    @Test
    void rejectsARangeThatEndsBeforeOrWhenItStarts() {
        assertThatThrownBy(() -> new AuditSearchCriteria(null, null, T2, T1)).isInstanceOf(DomainValidationException.class);
        assertThatThrownBy(() -> new AuditSearchCriteria(null, null, T1, T1)).isInstanceOf(DomainValidationException.class);
    }
}
