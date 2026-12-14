package com.ecommerce.application.identity;

import com.ecommerce.domain.audit.AuditAction;
import com.ecommerce.domain.audit.AuditEntry;
import com.ecommerce.domain.audit.AuditLog;
import com.ecommerce.domain.audit.AuditTarget;
import com.ecommerce.domain.identity.Email;
import com.ecommerce.domain.identity.PasswordHash;
import com.ecommerce.domain.identity.User;
import com.ecommerce.domain.identity.UserRepository;
import com.ecommerce.domain.shared.DomainValidationException;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.annotation.Transactional;

/**
 * Checks the credentials and issues a token. Every failure answers the same 401, and an unknown
 * email still pays for one hash check, so neither the message nor the response time tells a
 * caller which emails are registered.
 */
public class LoginHandler {

    /** Longest attempted email kept in the audit details. */
    private static final int MAX_AUDITED_EMAIL_LENGTH = Email.MAX_LENGTH;

    private final UserRepository users;
    private final PasswordHasher passwordHasher;
    private final TokenIssuer tokenIssuer;
    private final AuditLog auditLog;
    private final Clock clock;
    private final PasswordHash unknownUserHash;

    public LoginHandler(UserRepository users, PasswordHasher passwordHasher, TokenIssuer tokenIssuer,
                        AuditLog auditLog, Clock clock) {
        this.users = users;
        this.passwordHasher = passwordHasher;
        this.tokenIssuer = tokenIssuer;
        this.auditLog = auditLog;
        this.clock = clock;
        // Compared against when the email is unknown; no password can match a random value.
        this.unknownUserHash = passwordHasher.hash(UUID.randomUUID().toString());
    }

    @Transactional
    public LoginResult handle(LoginCommand command) {
        var now = clock.instant();
        Optional<User> found = parse(command.email()).flatMap(users::findByEmail);
        if (found.isEmpty()) {
            passwordHasher.matches(command.password(), unknownUserHash);
            throw failure(now, command.email(), null, "UNKNOWN_EMAIL");
        }
        var user = found.get();
        if (!passwordHasher.matches(command.password(), user.passwordHash())) {
            throw failure(now, command.email(), user, "WRONG_PASSWORD");
        }
        if (!user.isEnabled()) {
            throw failure(now, command.email(), user, "USER_DISABLED");
        }
        auditLog.record(AuditEntry.of(now, user.id(), AuditAction.LOGIN_SUCCEEDED, AuditTarget.user(user.id())));
        return LoginResult.bearer(tokenIssuer.issue(user), UserResult.from(user));
    }

    private static Optional<Email> parse(String email) {
        try {
            return Optional.of(new Email(email));
        } catch (DomainValidationException e) {
            return Optional.empty();
        }
    }

    /**
     * Records the failure in its own transaction, because throwing rolls back this one
     * (ADR 0009), and returns the exception to throw.
     */
    private InvalidCredentialsException failure(Instant now, String attemptedEmail, @Nullable User user,
                                                String reason) {
        var details = new HashMap<String, String>();
        details.put("email", truncate(attemptedEmail.strip()));
        details.put("reason", reason);
        var target = user == null ? null : AuditTarget.user(user.id());
        auditLog.recordIndependently(AuditEntry.of(now, null, AuditAction.LOGIN_FAILED, target, details));
        return new InvalidCredentialsException();
    }

    private static String truncate(String value) {
        return value.length() <= MAX_AUDITED_EMAIL_LENGTH ? value : value.substring(0, MAX_AUDITED_EMAIL_LENGTH);
    }
}
