package com.ecommerce.application.shared;

/** The caller could not be authenticated (401). The message never says why. */
public abstract class AuthenticationFailedException extends RuntimeException {

    protected AuthenticationFailedException(String message) {
        super(message);
    }
}
