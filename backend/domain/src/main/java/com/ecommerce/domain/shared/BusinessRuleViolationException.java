package com.ecommerce.domain.shared;

/**
 * A well-formed request that the current state does not allow, such as an administrator
 * disabling their own account (422).
 */
public class BusinessRuleViolationException extends RuntimeException {

    public BusinessRuleViolationException(String message) {
        super(message);
    }
}
