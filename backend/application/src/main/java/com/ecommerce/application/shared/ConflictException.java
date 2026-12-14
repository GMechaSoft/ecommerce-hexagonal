package com.ecommerce.application.shared;

/** The request clashes with the current state, such as a duplicate key (409). */
public abstract class ConflictException extends RuntimeException {

    protected ConflictException(String message) {
        super(message);
    }
}
