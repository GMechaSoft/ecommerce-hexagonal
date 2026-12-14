package com.ecommerce.application.identity;

import com.ecommerce.application.shared.ConflictException;

public class EmailAlreadyRegisteredException extends ConflictException {

    public EmailAlreadyRegisteredException() {
        super("A user with this email already exists");
    }
}
