package com.ecommerce.domain.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.shared.DomainValidationException;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AuditEntryTest {

    private static final Instant NOW = Instant.parse("2026-12-13T10:00:00Z");

    @Test
    void createsAnEntryWithAGeneratedId() {
        var actor = UserId.newId();

        var entry = AuditEntry.of(NOW, actor, AuditAction.USER_CREATED, AuditTarget.user(actor));

        assertThat(entry.id()).isNotNull();
        assertThat(entry.occurredAt()).isEqualTo(NOW);
        assertThat(entry.actor()).isEqualTo(actor);
        assertThat(entry.target()).isEqualTo(new AuditTarget("USER", actor.toString()));
        assertThat(entry.details()).isEmpty();
    }

    @Test
    void allowsAnEntryWithoutActorOrTarget() {
        var entry = AuditEntry.of(NOW, null, AuditAction.LOGIN_FAILED, null, Map.of("email", "x@y.z"));

        assertThat(entry.actor()).isNull();
        assertThat(entry.target()).isNull();
    }

    @Test
    void sortsAndFreezesTheDetails() {
        var details = new HashMap<String, String>();
        details.put("b", "2");
        details.put("a", "1");

        var entry = AuditEntry.of(NOW, null, AuditAction.LOGIN_FAILED, null, details);
        details.put("c", "3");

        assertThat(entry.details()).containsExactly(Map.entry("a", "1"), Map.entry("b", "2"));
        assertThatThrownBy(() -> entry.details().put("d", "4"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void rejectsATargetWithoutId() {
        assertThatThrownBy(() -> new AuditTarget("USER", " "))
                .isInstanceOf(DomainValidationException.class);
    }
}
