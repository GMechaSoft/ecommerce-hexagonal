package com.ecommerce.application.identity;

import static com.ecommerce.application.identity.Fixtures.CLOCK;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.application.support.InMemoryUserRepository;
import com.ecommerce.application.support.RecordingAuditLog;
import com.ecommerce.domain.audit.AuditAction;
import com.ecommerce.domain.identity.Role;
import com.ecommerce.domain.identity.User;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.shared.BusinessRuleViolationException;
import org.junit.jupiter.api.Test;

class ChangeUserStatusHandlerTest {

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final RecordingAuditLog auditLog = new RecordingAuditLog();
    private final ChangeUserStatusHandler handler = new ChangeUserStatusHandler(users, auditLog, CLOCK);
    private final User admin = users.add(Fixtures.user("admin@example.com", Role.ADMIN));
    private final User ana = users.add(Fixtures.user("ana@example.com", Role.CUSTOMER));

    @Test
    void disablesAUserAndAuditsIt() {
        var result = handler.handle(new ChangeUserStatusCommand(admin.id(), ana.id(), false));

        assertThat(result.enabled()).isFalse();
        assertThat(ana.isEnabled()).isFalse();
        assertThat(users.saves).isEqualTo(1);
        assertThat(auditLog.inTransaction).singleElement().satisfies(entry -> {
            assertThat(entry.action()).isEqualTo(AuditAction.USER_DISABLED);
            assertThat(entry.actor()).isEqualTo(admin.id());
        });
    }

    @Test
    void enablesADisabledUser() {
        ana.disable();

        var result = handler.handle(new ChangeUserStatusCommand(admin.id(), ana.id(), true));

        assertThat(result.enabled()).isTrue();
        assertThat(auditLog.inTransaction).singleElement()
                .satisfies(entry -> assertThat(entry.action()).isEqualTo(AuditAction.USER_ENABLED));
    }

    @Test
    void changesNothingWhenTheUserIsAlreadyInThatState() {
        var result = handler.handle(new ChangeUserStatusCommand(admin.id(), ana.id(), true));

        assertThat(result.enabled()).isTrue();
        assertThat(users.saves).isZero();
        assertThat(auditLog.inTransaction).isEmpty();
    }

    @Test
    void forbidsAnAdministratorToDisableThemself() {
        assertThatThrownBy(() -> handler.handle(new ChangeUserStatusCommand(admin.id(), admin.id(), false)))
                .isInstanceOf(BusinessRuleViolationException.class);
        assertThat(admin.isEnabled()).isTrue();
    }

    @Test
    void failsForAnUnknownUser() {
        assertThatThrownBy(() -> handler.handle(new ChangeUserStatusCommand(admin.id(), UserId.newId(), false)))
                .isInstanceOf(UserNotFoundException.class);
    }
}
