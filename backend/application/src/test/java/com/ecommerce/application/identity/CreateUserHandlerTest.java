package com.ecommerce.application.identity;

import static com.ecommerce.application.identity.Fixtures.CLOCK;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.application.support.InMemoryUserRepository;
import com.ecommerce.application.support.RecordingAuditLog;
import com.ecommerce.domain.audit.AuditAction;
import com.ecommerce.domain.audit.AuditTarget;
import com.ecommerce.domain.identity.Role;
import com.ecommerce.domain.identity.User;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CreateUserHandlerTest {

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final RecordingAuditLog auditLog = new RecordingAuditLog();
    private final CreateUserHandler handler = new CreateUserHandler(users, new FakePasswordHasher(), auditLog, CLOCK);
    private final User admin = users.add(Fixtures.user("admin@example.com", Role.ADMIN));

    @Test
    void createsAUserWithTheRequestedRole() {
        var result = handler.handle(new CreateUserCommand(admin.id(), "boss@example.com", "Boss", "secret-pass", Role.ADMIN));

        assertThat(result.role()).isEqualTo(Role.ADMIN);
        assertThat(users.findById(result.id())).isPresent();
    }

    @Test
    void auditsTheAdministratorAsActorAndTheRole() {
        var result = handler.handle(new CreateUserCommand(admin.id(), "ana@example.com", "Ana", "secret-pass", Role.CUSTOMER));

        assertThat(auditLog.inTransaction).singleElement().satisfies(entry -> {
            assertThat(entry.action()).isEqualTo(AuditAction.USER_CREATED);
            assertThat(entry.actor()).isEqualTo(admin.id());
            assertThat(entry.target()).isEqualTo(AuditTarget.user(result.id()));
            assertThat(entry.details()).isEqualTo(Map.of("role", "CUSTOMER"));
        });
    }

    @Test
    void rejectsADuplicateEmail() {
        assertThatThrownBy(() -> handler.handle(
                new CreateUserCommand(admin.id(), "admin@example.com", "Again", "secret-pass", Role.CUSTOMER)))
                .isInstanceOf(EmailAlreadyRegisteredException.class);
    }
}
