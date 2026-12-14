package com.ecommerce.application.identity;

import com.ecommerce.domain.audit.AuditAction;
import com.ecommerce.domain.audit.AuditEntry;
import com.ecommerce.domain.audit.AuditLog;
import com.ecommerce.domain.audit.AuditTarget;
import com.ecommerce.domain.identity.UserRepository;
import java.time.Clock;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;

public class CreateUserHandler {

    private final UserCreator userCreator;
    private final AuditLog auditLog;
    private final Clock clock;

    public CreateUserHandler(UserRepository users, PasswordHasher passwordHasher, AuditLog auditLog, Clock clock) {
        this.userCreator = new UserCreator(users, passwordHasher);
        this.auditLog = auditLog;
        this.clock = clock;
    }

    @Transactional
    public UserResult handle(CreateUserCommand command) {
        var now = clock.instant();
        var user = userCreator.create(command.email(), command.fullName(), command.password(), command.role(), now);
        auditLog.record(AuditEntry.of(now, command.requestedBy(), AuditAction.USER_CREATED,
                AuditTarget.user(user.id()), Map.of("role", user.role().name())));
        return UserResult.from(user);
    }
}
