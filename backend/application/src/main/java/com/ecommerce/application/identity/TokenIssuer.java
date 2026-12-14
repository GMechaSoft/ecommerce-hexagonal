package com.ecommerce.application.identity;

import com.ecommerce.domain.identity.User;

/** Issues the access token a user presents on later requests. Implemented in {@code security}. */
public interface TokenIssuer {

    IssuedToken issue(User user);
}
