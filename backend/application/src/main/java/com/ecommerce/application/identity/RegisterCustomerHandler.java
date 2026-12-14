package com.ecommerce.application.identity;

import com.ecommerce.domain.audit.AuditAction;
import com.ecommerce.domain.audit.AuditEntry;
import com.ecommerce.domain.audit.AuditLog;
import com.ecommerce.domain.audit.AuditTarget;
import com.ecommerce.domain.identity.Role;
import com.ecommerce.domain.identity.UserRepository;
import java.time.Clock;
import org.springframework.transaction.annotation.Transactional;

public class RegisterCustomerHandler {

    private final UserCreator userCreator;
    private final AuditLog auditLog;
    private final Clock clock;

    public RegisterCustomerHandler(UserRepository users, PasswordHasher passwordHasher, AuditLog auditLog,
                                   Clock clock) {
        this.userCreator = new UserCreator(users, passwordHasher);
        this.auditLog = auditLog;
        this.clock = clock;
    }

    @Transactional
    public UserResult handle(RegisterCustomerCommand command) {
        var now = clock.instant();
        var user = userCreator.create(command.email(), command.fullName(), command.password(), Role.CUSTOMER, now);
        // The new user is the actor: they registered themselves.
        auditLog.record(AuditEntry.of(now, user.id(), AuditAction.USER_REGISTERED, AuditTarget.user(user.id())));
        return UserResult.from(user);
    }
}
