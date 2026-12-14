package com.ecommerce.application.identity;

import com.ecommerce.domain.shared.Preconditions;

public record LoginCommand(String email, String password) {

    public LoginCommand {
        Preconditions.requireValue(email, "email");
        Preconditions.requireValue(password, "password");
    }

    @Override
    public String toString() {
        return "LoginCommand[email=" + email + ", password=****]";
    }
}
