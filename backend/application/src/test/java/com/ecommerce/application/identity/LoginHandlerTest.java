package com.ecommerce.application.identity;

import static com.ecommerce.application.identity.Fixtures.CLOCK;
import static com.ecommerce.application.identity.Fixtures.NOW;
import static com.ecommerce.application.identity.Fixtures.PASSWORD;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.application.support.InMemoryUserRepository;
import com.ecommerce.application.support.RecordingAuditLog;
import com.ecommerce.domain.audit.AuditAction;
import com.ecommerce.domain.audit.AuditTarget;
import com.ecommerce.domain.identity.Role;
import com.ecommerce.domain.identity.User;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class LoginHandlerTest {

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final RecordingAuditLog auditLog = new RecordingAuditLog();
    private final FakePasswordHasher passwordHasher = new FakePasswordHasher();
    private final TokenIssuer tokenIssuer =
            user -> new IssuedToken("token-for-" + user.id(), NOW.plus(Duration.ofHours(1)));
    private final LoginHandler handler = new LoginHandler(users, passwordHasher, tokenIssuer, auditLog, CLOCK);
    private final User ana = users.add(Fixtures.user("ana@example.com", Role.CUSTOMER));

    @Test
    void issuesABearerTokenForValidCredentials() {
        var result = handler.handle(new LoginCommand(" ANA@example.com ", PASSWORD));

        assertThat(result.accessToken()).isEqualTo("token-for-" + ana.id());
        assertThat(result.tokenType()).isEqualTo("Bearer");
        assertThat(result.expiresAt()).isEqualTo(NOW.plus(Duration.ofHours(1)));
        assertThat(result.user().id()).isEqualTo(ana.id());
    }

    @Test
    void auditsASuccessfulLoginInTheSameTransaction() {
        handler.handle(new LoginCommand("ana@example.com", PASSWORD));

        assertThat(auditLog.independent).isEmpty();
        assertThat(auditLog.inTransaction).singleElement().satisfies(entry -> {
            assertThat(entry.action()).isEqualTo(AuditAction.LOGIN_SUCCEEDED);
            assertThat(entry.actor()).isEqualTo(ana.id());
        });
    }

    @Test
    void rejectsAWrongPasswordAndAuditsItIndependently() {
        assertThatThrownBy(() -> handler.handle(new LoginCommand("ana@example.com", "wrong-password")))
                .isInstanceOf(InvalidCredentialsException.class);

        assertThat(auditLog.inTransaction).isEmpty();
        assertThat(auditLog.independent).singleElement().satisfies(entry -> {
            assertThat(entry.action()).isEqualTo(AuditAction.LOGIN_FAILED);
            assertThat(entry.actor()).isNull();
            assertThat(entry.target()).isEqualTo(AuditTarget.user(ana.id()));
            assertThat(entry.details()).containsEntry("reason", "WRONG_PASSWORD").containsEntry("email", "ana@example.com");
        });
    }

    @Test
    void rejectsAnUnknownEmailAfterCheckingAPasswordAnyway() {
        var checksBefore = passwordHasher.checks;

        assertThatThrownBy(() -> handler.handle(new LoginCommand("nobody@example.com", PASSWORD)))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid email or password");

        assertThat(passwordHasher.checks).isEqualTo(checksBefore + 1);
        assertThat(auditLog.independent).singleElement().satisfies(entry -> {
            assertThat(entry.target()).isNull();
            assertThat(entry.details()).containsEntry("reason", "UNKNOWN_EMAIL");
        });
    }

    @Test
    void treatsAMalformedEmailAsUnknown() {
        assertThatThrownBy(() -> handler.handle(new LoginCommand("not-an-email", PASSWORD)))
                .isInstanceOf(InvalidCredentialsException.class);
        assertThat(auditLog.independent).singleElement()
                .satisfies(entry -> assertThat(entry.details()).containsEntry("email", "not-an-email"));
    }

    @Test
    void rejectsADisabledUserWithTheSameMessage() {
        ana.disable();

        assertThatThrownBy(() -> handler.handle(new LoginCommand("ana@example.com", PASSWORD)))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid email or password");
        assertThat(auditLog.independent).singleElement()
                .satisfies(entry -> assertThat(entry.details()).containsEntry("reason", "USER_DISABLED"));
    }
}
