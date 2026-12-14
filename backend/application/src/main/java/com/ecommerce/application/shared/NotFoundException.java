package com.ecommerce.application.shared;

/** The requested resource does not exist (404). */
public abstract class NotFoundException extends RuntimeException {

    protected NotFoundException(String message) {
        super(message);
    }
}
