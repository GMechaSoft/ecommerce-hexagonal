package com.ecommerce.persistence.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Checks that V1 applies and that its constraints reject what the domain should never
 * produce. Plain SQL on purpose: these tests cover the schema, not the adapters.
 */
@DataJpaTest
class IdentitySchemaTest {

    private static final String VALID_HASH = "{bcrypt}$2a$10$abcdefghijklmnopqrstuuvwxyz0123456789ABCDEFGHIJKLMNOPQ";

    @Autowired
    private JdbcClient jdbc;

    @Test
    void appliesTheIdentityMigration() {
        var applied = jdbc.sql("SELECT success FROM flyway_schema_history WHERE version = '1'")
                .query(Boolean.class)
                .single();

        assertThat(applied).isTrue();
    }

    @Test
    void acceptsAValidUser() {
        var id = UUID.randomUUID();
        insertUser(id, "ana@example.com", "Ana", "CUSTOMER");

        var count = jdbc.sql("SELECT count(*) FROM app_user WHERE id = :id").param("id", id).query(Long.class).single();

        assertThat(count).isEqualTo(1L);
    }

    @Test
    void rejectsADuplicateEmail() {
        insertUser(UUID.randomUUID(), "ana@example.com", "Ana", "CUSTOMER");

        assertThatThrownBy(() -> insertUser(UUID.randomUUID(), "ana@example.com", "Other", "ADMIN"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uq_app_user_email");
    }

    @Test
    void rejectsAnEmailThatIsNotLowerCase() {
        assertThatThrownBy(() -> insertUser(UUID.randomUUID(), "Ana@Example.com", "Ana", "CUSTOMER"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_app_user_email_lower_case");
    }

    @Test
    void rejectsABlankFullName() {
        assertThatThrownBy(() -> insertUser(UUID.randomUUID(), "ana@example.com", "   ", "CUSTOMER"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_app_user_full_name_not_blank");
    }

    @Test
    void rejectsAnUnknownRole() {
        assertThatThrownBy(() -> insertUser(UUID.randomUUID(), "ana@example.com", "Ana", "ROOT"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_app_user_role");
    }

    @Test
    void acceptsAnAuditEntryWithoutActorOrTarget() {
        var id = insertAuditEntry(null, null, null);

        var count = jdbc.sql("SELECT count(*) FROM audit_entry WHERE id = :id").param("id", id).query(Long.class).single();

        assertThat(count).isEqualTo(1L);
    }

    @Test
    void rejectsAnAuditTargetTypeWithoutId() {
        assertThatThrownBy(() -> insertAuditEntry(null, "USER", null))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_audit_entry_target");
    }

    @Test
    void rejectsAnAuditActorThatDoesNotExist() {
        assertThatThrownBy(() -> insertAuditEntry(UUID.randomUUID(), null, null))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("fk_audit_entry_actor");
    }

    private void insertUser(UUID id, String email, String fullName, String role) {
        jdbc.sql("""
                INSERT INTO app_user (id, email, full_name, password_hash, role, enabled, created_at, version)
                VALUES (:id, :email, :fullName, :hash, :role, TRUE, :createdAt, 0)
                """)
                .param("id", id)
                .param("email", email)
                .param("fullName", fullName)
                .param("hash", VALID_HASH)
                .param("role", role)
                .param("createdAt", Timestamp.from(Instant.now()))
                .update();
    }

    private UUID insertAuditEntry(@Nullable UUID actorId, @Nullable String targetType, @Nullable String targetId) {
        var id = UUID.randomUUID();
        jdbc.sql("""
                INSERT INTO audit_entry (id, occurred_at, actor_id, action, target_type, target_id)
                VALUES (:id, :occurredAt, :actorId, 'LOGIN_FAILED', :targetType, :targetId)
                """)
                .param("id", id)
                .param("occurredAt", Timestamp.from(Instant.now()))
                .param("actorId", actorId)
                .param("targetType", targetType)
                .param("targetId", targetId)
                .update();
        return id;
    }
}
