package com.ecommerce.persistence.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.domain.audit.AuditAction;
import com.ecommerce.domain.audit.AuditEntry;
import com.ecommerce.domain.audit.AuditLog;
import com.ecommerce.domain.audit.AuditTarget;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.persistence.AdaptersTestConfiguration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@DataJpaTest
@Import(AdaptersTestConfiguration.class)
class JpaAuditLogTest {

    private static final Instant NOW = Instant.parse("2026-12-13T10:00:00Z");

    @Autowired
    private AuditLog auditLog;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void storesTheEntryWithItsDetailsAsJson() {
        var target = new AuditTarget("USER", UUID.randomUUID().toString());
        var entry = AuditEntry.of(NOW, null, AuditAction.LOGIN_FAILED, target, Map.of("email", "ana@example.com"));

        auditLog.record(entry);
        entityManager.flush();

        var row = jdbc.sql("SELECT action, target_type, target_id, details ->> 'email' AS email, actor_id"
                        + " FROM audit_entry WHERE id = :id")
                .param("id", entry.id())
                .query((rs, n) -> new String[] {rs.getString("action"), rs.getString("target_type"),
                        rs.getString("target_id"), rs.getString("email"), rs.getString("actor_id")})
                .single();
        assertThat(row).containsExactly("LOGIN_FAILED", "USER", target.id(), "ana@example.com", null);
    }

    @Test
    void storesNullDetailsWhenThereAreNone() {
        var entry = AuditEntry.of(NOW, null, AuditAction.LOGIN_FAILED, null);

        auditLog.record(entry);
        entityManager.flush();

        var details = jdbc.sql("SELECT details IS NULL FROM audit_entry WHERE id = :id")
                .param("id", entry.id())
                .query(Boolean.class)
                .single();
        assertThat(details).isTrue();
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void refusesToRecordOutsideATransaction() {
        var entry = AuditEntry.of(NOW, UserId.newId(), AuditAction.USER_CREATED, null);

        assertThatThrownBy(() -> auditLog.record(entry)).isInstanceOf(IllegalTransactionStateException.class);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void recordsIndependentlyInItsOwnCommittedTransaction() {
        var entry = AuditEntry.of(NOW, null, AuditAction.LOGIN_FAILED, null, Map.of("reason", "UNKNOWN_EMAIL"));

        auditLog.recordIndependently(entry);

        var count = jdbc.sql("SELECT count(*) FROM audit_entry WHERE id = :id")
                .param("id", entry.id())
                .query(Long.class)
                .single();
        assertThat(count).isEqualTo(1L);
    }
}
