package com.ecommerce.composition.audit;

import com.ecommerce.application.audit.SearchAuditTrailHandler;
import com.ecommerce.domain.audit.AuditLog;
import com.ecommerce.domain.audit.AuditTrailReader;
import com.ecommerce.persistence.audit.JpaAuditLog;
import com.ecommerce.persistence.audit.JpaAuditTrailReader;
import jakarta.persistence.EntityManager;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

/** Wires the audit feature; every bean is declared by its port (ADR 0007). */
@AutoConfiguration
class AuditConfiguration {

    /** Exposed as a bean so that its {@code @Transactional} propagation rules apply. */
    @Bean
    AuditLog auditLog(EntityManager entityManager) {
        return new JpaAuditLog(entityManager);
    }

    @Bean
    AuditTrailReader auditTrailReader(EntityManager entityManager) {
        return new JpaAuditTrailReader(entityManager);
    }

    @Bean
    SearchAuditTrailHandler searchAuditTrailHandler(AuditTrailReader reader) {
        return new SearchAuditTrailHandler(reader);
    }
}
