package com.ecommerce.application.identity;

import com.ecommerce.domain.audit.AuditAction;
import com.ecommerce.domain.audit.AuditEntry;
import com.ecommerce.domain.audit.AuditLog;
import com.ecommerce.domain.audit.AuditTarget;
import com.ecommerce.domain.identity.Role;
import com.ecommerce.domain.identity.UserRepository;
import java.time.Clock;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates the first administrator when there is none, so a fresh installation can be managed
 * without a password in the repository. Does nothing once any administrator exists.
 */
public class BootstrapAdminHandler {

    private final UserRepository users;
    private final UserCreator userCreator;
    private final AuditLog auditLog;
    private final Clock clock;

    public BootstrapAdminHandler(UserRepository users, PasswordHasher passwordHasher, AuditLog auditLog,
                                 Clock clock) {
        this.users = users;
        this.userCreator = new UserCreator(users, passwordHasher);
        this.auditLog = auditLog;
        this.clock = clock;
    }

    /** Returns whether an administrator was created. */
    @Transactional
    public boolean handle(BootstrapAdminCommand command) {
        if (users.existsByRole(Role.ADMIN)) {
            return false;
        }
        var now = clock.instant();
        var admin = userCreator.create(command.email(), command.fullName(), command.password(), Role.ADMIN, now);
        // No actor: the system acts at startup, not a signed-in user.
        auditLog.record(AuditEntry.of(now, null, AuditAction.USER_CREATED, AuditTarget.user(admin.id()),
                Map.of("role", Role.ADMIN.name(), "source", "bootstrap")));
        return true;
    }
}
