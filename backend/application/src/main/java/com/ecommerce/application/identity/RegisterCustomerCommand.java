package com.ecommerce.application.identity;

import com.ecommerce.domain.shared.Preconditions;

/** Public sign-up: always creates a {@code CUSTOMER}. */
public record RegisterCustomerCommand(String email, String fullName, String password) {

    public RegisterCustomerCommand {
        Preconditions.requireText(email, "email");
        Preconditions.requireText(fullName, "fullName");
        Preconditions.requireValue(password, "password");
    }

    @Override
    public String toString() {
        return "RegisterCustomerCommand[email=" + email + ", password=****]";
    }
}
