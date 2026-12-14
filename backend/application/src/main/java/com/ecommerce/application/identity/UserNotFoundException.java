package com.ecommerce.application.identity;

import com.ecommerce.application.shared.NotFoundException;
import com.ecommerce.domain.identity.UserId;

public class UserNotFoundException extends NotFoundException {

    public UserNotFoundException(UserId id) {
        super("User " + id + " not found");
    }
}
