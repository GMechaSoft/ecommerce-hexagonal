package com.ecommerce.application.identity;

import static com.ecommerce.application.identity.Fixtures.CLOCK;
import static com.ecommerce.application.identity.Fixtures.NOW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.application.support.InMemoryUserRepository;
import com.ecommerce.application.support.RecordingAuditLog;
import com.ecommerce.domain.audit.AuditAction;
import com.ecommerce.domain.audit.AuditTarget;
import com.ecommerce.domain.identity.Email;
import com.ecommerce.domain.identity.Role;
import com.ecommerce.domain.shared.DomainValidationException;
import org.junit.jupiter.api.Test;

class RegisterCustomerHandlerTest {

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final RecordingAuditLog auditLog = new RecordingAuditLog();
    private final RegisterCustomerHandler handler =
            new RegisterCustomerHandler(users, new FakePasswordHasher(), auditLog, CLOCK);

    @Test
    void registersAnEnabledCustomerWithAHashedPassword() {
        var result = handler.handle(new RegisterCustomerCommand("Ana@Example.com", "Ana", "secret-pass"));

        assertThat(result.email()).isEqualTo("ana@example.com");
        assertThat(result.role()).isEqualTo(Role.CUSTOMER);
        assertThat(result.enabled()).isTrue();
        assertThat(result.createdAt()).isEqualTo(NOW);
        var stored = users.findByEmail(new Email("ana@example.com")).orElseThrow();
        assertThat(stored.passwordHash().value()).isEqualTo("hashed:secret-pass");
    }

    @Test
    void auditsTheRegistrationWithTheNewUserAsActor() {
        var result = handler.handle(new RegisterCustomerCommand("ana@example.com", "Ana", "secret-pass"));

        assertThat(auditLog.inTransaction).singleElement().satisfies(entry -> {
            assertThat(entry.action()).isEqualTo(AuditAction.USER_REGISTERED);
            assertThat(entry.actor()).isEqualTo(result.id());
            assertThat(entry.target()).isEqualTo(AuditTarget.user(result.id()));
            assertThat(entry.occurredAt()).isEqualTo(NOW);
        });
    }

    @Test
    void rejectsAnEmailThatIsAlreadyRegistered() {
        users.add(Fixtures.user("ana@example.com", Role.CUSTOMER));

        assertThatThrownBy(() -> handler.handle(new RegisterCustomerCommand("ANA@example.com", "Ana", "secret-pass")))
                .isInstanceOf(EmailAlreadyRegisteredException.class);
        assertThat(auditLog.inTransaction).isEmpty();
    }

    @Test
    void rejectsAShortPassword() {
        assertThatThrownBy(() -> handler.handle(new RegisterCustomerCommand("ana@example.com", "Ana", "short")))
                .isInstanceOf(DomainValidationException.class)
                .hasMessageContaining("at least 8");
        assertThat(users.saves).isZero();
    }

    @Test
    void rejectsAPasswordLongerThan72Bytes() {
        // 37 two-byte characters: 37 chars but 74 bytes in UTF-8.
        var password = "ñ".repeat(37);

        assertThatThrownBy(() -> handler.handle(new RegisterCustomerCommand("ana@example.com", "Ana", password)))
                .isInstanceOf(DomainValidationException.class)
                .hasMessageContaining("72 bytes");
    }

    @Test
    void neverShowsThePasswordInTheCommandText() {
        assertThat(new RegisterCustomerCommand("ana@example.com", "Ana", "secret-pass").toString())
                .doesNotContain("secret-pass");
    }
}
