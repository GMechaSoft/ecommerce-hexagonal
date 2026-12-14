package com.ecommerce.application.identity;

import static com.ecommerce.application.identity.Fixtures.CLOCK;
import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.application.support.InMemoryUserRepository;
import com.ecommerce.application.support.RecordingAuditLog;
import com.ecommerce.domain.audit.AuditAction;
import com.ecommerce.domain.identity.Email;
import com.ecommerce.domain.identity.Role;
import org.junit.jupiter.api.Test;

class BootstrapAdminHandlerTest {

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final RecordingAuditLog auditLog = new RecordingAuditLog();
    private final BootstrapAdminHandler handler = new BootstrapAdminHandler(users, new FakePasswordHasher(), auditLog, CLOCK);
    private final BootstrapAdminCommand command = new BootstrapAdminCommand("root@example.com", "Root", "secret-pass");

    @Test
    void createsTheFirstAdministratorWithoutActor() {
        assertThat(handler.handle(command)).isTrue();

        var admin = users.findByEmail(new Email("root@example.com")).orElseThrow();
        assertThat(admin.role()).isEqualTo(Role.ADMIN);
        assertThat(auditLog.inTransaction).singleElement().satisfies(entry -> {
            assertThat(entry.action()).isEqualTo(AuditAction.USER_CREATED);
            assertThat(entry.actor()).isNull();
            assertThat(entry.details()).containsEntry("source", "bootstrap");
        });
    }

    @Test
    void doesNothingWhenAnAdministratorExists() {
        users.add(Fixtures.user("admin@example.com", Role.ADMIN));

        assertThat(handler.handle(command)).isFalse();
        assertThat(users.findByEmail(new Email("root@example.com"))).isEmpty();
        assertThat(auditLog.inTransaction).isEmpty();
    }
}
