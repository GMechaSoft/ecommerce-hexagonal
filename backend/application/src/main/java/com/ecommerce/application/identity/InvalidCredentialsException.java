package com.ecommerce.application.identity;

import com.ecommerce.application.shared.AuthenticationFailedException;

/**
 * Wrong email, wrong password or disabled account: the message is the same for all three, so
 * a caller cannot learn which emails are registered.
 */
public class InvalidCredentialsException extends AuthenticationFailedException {

    public InvalidCredentialsException() {
        super("Invalid email or password");
    }
}
