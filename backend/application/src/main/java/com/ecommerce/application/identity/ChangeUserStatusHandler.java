package com.ecommerce.application.identity;

import com.ecommerce.domain.audit.AuditAction;
import com.ecommerce.domain.audit.AuditEntry;
import com.ecommerce.domain.audit.AuditLog;
import com.ecommerce.domain.audit.AuditTarget;
import com.ecommerce.domain.identity.UserRepository;
import com.ecommerce.domain.shared.BusinessRuleViolationException;
import java.time.Clock;
import org.springframework.transaction.annotation.Transactional;

/**
 * Enables or disables a user. Asking for the current state changes nothing and records
 * nothing. An administrator cannot disable their own account, so the last one cannot lock
 * everybody out.
 */
public class ChangeUserStatusHandler {

    private final UserRepository users;
    private final AuditLog auditLog;
    private final Clock clock;

    public ChangeUserStatusHandler(UserRepository users, AuditLog auditLog, Clock clock) {
        this.users = users;
        this.auditLog = auditLog;
        this.clock = clock;
    }

    @Transactional
    public UserResult handle(ChangeUserStatusCommand command) {
        var user = users.findById(command.userId()).orElseThrow(() -> new UserNotFoundException(command.userId()));
        if (user.isEnabled() == command.enabled()) {
            return UserResult.from(user);
        }
        if (!command.enabled() && user.id().equals(command.requestedBy())) {
            throw new BusinessRuleViolationException("An administrator cannot disable their own account");
        }
        if (command.enabled()) {
            user.enable();
        } else {
            user.disable();
        }
        users.save(user);
        var action = command.enabled() ? AuditAction.USER_ENABLED : AuditAction.USER_DISABLED;
        auditLog.record(AuditEntry.of(clock.instant(), command.requestedBy(), action, AuditTarget.user(user.id())));
        return UserResult.from(user);
    }
}
