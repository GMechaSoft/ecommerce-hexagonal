package com.ecommerce.persistence.audit;

import com.ecommerce.domain.audit.AuditEntry;
import com.ecommerce.domain.audit.AuditLog;
import jakarta.persistence.EntityManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@link AuditLog} on JPA: inserts only. The transaction annotations take effect because
 * {@code composition} exposes this class as a Spring bean.
 */
public class JpaAuditLog implements AuditLog {

    private final EntityManager entityManager;

    public JpaAuditLog(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    /** Fails without a transaction: an entry must commit or roll back with its action. */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(AuditEntry entry) {
        entityManager.persist(AuditEntryMapper.toEntity(entry));
    }

    /** Commits on its own, so the entry survives the caller's rollback (ADR 0009). */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordIndependently(AuditEntry entry) {
        entityManager.persist(AuditEntryMapper.toEntity(entry));
    }
}
