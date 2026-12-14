package com.ecommerce.application.identity;

import com.ecommerce.domain.identity.Role;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.shared.Preconditions;

/** An administrator creates a user with any role. */
public record CreateUserCommand(UserId requestedBy, String email, String fullName, String password, Role role) {

    public CreateUserCommand {
        Preconditions.requireValue(requestedBy, "requestedBy");
        Preconditions.requireText(email, "email");
        Preconditions.requireText(fullName, "fullName");
        Preconditions.requireValue(password, "password");
        Preconditions.requireValue(role, "role");
    }

    @Override
    public String toString() {
        return "CreateUserCommand[requestedBy=" + requestedBy + ", email=" + email + ", role=" + role
                + ", password=****]";
    }
}
