package com.ecommerce.composition.audit;

import com.ecommerce.domain.audit.AuditLog;
import com.ecommerce.persistence.audit.JpaAuditLog;
import jakarta.persistence.EntityManager;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
class AuditConfiguration {

    /** Exposed as a bean so that its {@code @Transactional} propagation rules apply. */
    @Bean
    AuditLog auditLog(EntityManager entityManager) {
        return new JpaAuditLog(entityManager);
    }
}
