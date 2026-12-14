package com.ecommerce.application.identity;

import com.ecommerce.domain.identity.Email;
import com.ecommerce.domain.identity.Role;
import com.ecommerce.domain.identity.User;
import com.ecommerce.domain.identity.UserRepository;
import java.time.Instant;

/**
 * The steps every way of creating a user shares: unique email, password policy, hashing and
 * saving. Each handler keeps its own audit entry, because each records a different action.
 */
final class UserCreator {

    private final UserRepository users;
    private final PasswordHasher passwordHasher;

    UserCreator(UserRepository users, PasswordHasher passwordHasher) {
        this.users = users;
        this.passwordHasher = passwordHasher;
    }

    User create(String email, String fullName, String rawPassword, Role role, Instant now) {
        var address = new Email(email);
        // Checked first for a clear 409; the unique constraint still covers concurrent requests.
        if (users.existsByEmail(address)) {
            throw new EmailAlreadyRegisteredException();
        }
        var hash = passwordHasher.hash(PasswordPolicy.requireValid(rawPassword));
        var user = User.create(address, fullName, hash, role, now);
        users.save(user);
        return user;
    }
}
