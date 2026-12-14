package com.ecommerce.composition.identity;

import com.ecommerce.application.identity.BootstrapAdminCommand;
import com.ecommerce.application.identity.BootstrapAdminHandler;
import com.ecommerce.application.identity.ChangeUserStatusHandler;
import com.ecommerce.application.identity.CreateUserHandler;
import com.ecommerce.application.identity.GetUserHandler;
import com.ecommerce.application.identity.ListUsersHandler;
import com.ecommerce.application.identity.LoginHandler;
import com.ecommerce.application.identity.PasswordHasher;
import com.ecommerce.application.identity.RegisterCustomerHandler;
import com.ecommerce.application.identity.TokenIssuer;
import com.ecommerce.domain.audit.AuditLog;
import com.ecommerce.domain.identity.UserRepository;
import com.ecommerce.persistence.identity.JpaUserRepository;
import com.ecommerce.security.identity.BcryptPasswordHasher;
import com.ecommerce.security.identity.JwtDecoderFactory;
import com.ecommerce.security.identity.JwtKeys;
import com.ecommerce.security.identity.JwtTokenIssuer;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.jwt.JwtDecoder;

/**
 * Wires the identity feature. Every bean is declared by its port, so consumers never see an
 * implementation (ADR 0007). The {@link JwtDecoder} lives here too: {@code http} gets it
 * without depending on {@code security}, and the key is read in one place.
 */
@AutoConfiguration
@EnableConfigurationProperties({JwtProperties.class, BootstrapAdminProperties.class})
class IdentityConfiguration {

    private static final Log log = LogFactory.getLog(IdentityConfiguration.class);

    @Bean
    UserRepository userRepository(EntityManager entityManager) {
        return new JpaUserRepository(entityManager);
    }

    @Bean
    PasswordHasher passwordHasher() {
        return new BcryptPasswordHasher();
    }

    @Bean
    TokenIssuer tokenIssuer(JwtProperties jwt, Clock clock) {
        return new JwtTokenIssuer(JwtKeys.hmacSha256(jwt.requiredSecret()), jwt.issuer(), jwt.timeToLive(), clock);
    }

    @Bean
    JwtDecoder jwtDecoder(JwtProperties jwt) {
        return JwtDecoderFactory.hmacSha256(JwtKeys.hmacSha256(jwt.requiredSecret()), jwt.issuer());
    }

    @Bean
    RegisterCustomerHandler registerCustomerHandler(UserRepository users, PasswordHasher passwordHasher,
                                                    AuditLog auditLog, Clock clock) {
        return new RegisterCustomerHandler(users, passwordHasher, auditLog, clock);
    }

    @Bean
    CreateUserHandler createUserHandler(UserRepository users, PasswordHasher passwordHasher, AuditLog auditLog,
                                        Clock clock) {
        return new CreateUserHandler(users, passwordHasher, auditLog, clock);
    }

    @Bean
    LoginHandler loginHandler(UserRepository users, PasswordHasher passwordHasher, TokenIssuer tokenIssuer,
                              AuditLog auditLog, Clock clock) {
        return new LoginHandler(users, passwordHasher, tokenIssuer, auditLog, clock);
    }

    @Bean
    ChangeUserStatusHandler changeUserStatusHandler(UserRepository users, AuditLog auditLog, Clock clock) {
        return new ChangeUserStatusHandler(users, auditLog, clock);
    }

    @Bean
    GetUserHandler getUserHandler(UserRepository users) {
        return new GetUserHandler(users);
    }

    @Bean
    ListUsersHandler listUsersHandler(UserRepository users) {
        return new ListUsersHandler(users);
    }

    @Bean
    BootstrapAdminHandler bootstrapAdminHandler(UserRepository users, PasswordHasher passwordHasher,
                                                AuditLog auditLog, Clock clock) {
        return new BootstrapAdminHandler(users, passwordHasher, auditLog, clock);
    }

    /**
     * Creates the first administrator after startup. A half-configured bootstrap (email without
     * password, or the reverse) or an invalid value stops the application instead of being
     * ignored.
     */
    @Bean
    ApplicationRunner bootstrapAdminRunner(BootstrapAdminProperties admin, BootstrapAdminHandler handler) {
        return args -> {
            if (!admin.isConfigured()) {
                log.info("No bootstrap administrator configured (app.bootstrap.admin.*)");
                return;
            }
            var email = admin.email();
            var password = admin.password();
            if (email == null || password == null) {
                throw new IllegalStateException("app.bootstrap.admin needs both email and password");
            }
            if (handler.handle(new BootstrapAdminCommand(email, admin.fullName(), password))) {
                log.info("Created the bootstrap administrator");
            }
        };
    }
}
