package com.ecommerce.application.identity;

import com.ecommerce.domain.shared.Preconditions;

/** The first administrator, taken from configuration at startup. */
public record BootstrapAdminCommand(String email, String fullName, String password) {

    public BootstrapAdminCommand {
        Preconditions.requireText(email, "email");
        Preconditions.requireText(fullName, "fullName");
        Preconditions.requireValue(password, "password");
    }

    @Override
    public String toString() {
        return "BootstrapAdminCommand[email=" + email + ", password=****]";
    }
}
