package com.ecommerce.domain.shared;

/** A value or a command breaks a domain rule about its shape: the request is invalid (400). */
public class DomainValidationException extends RuntimeException {

    public DomainValidationException(String message) {
        super(message);
    }
}
