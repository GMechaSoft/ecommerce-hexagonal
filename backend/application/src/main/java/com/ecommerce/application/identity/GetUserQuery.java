package com.ecommerce.application.identity;

import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.shared.Preconditions;

public record GetUserQuery(UserId userId) {

    public GetUserQuery {
        Preconditions.requireValue(userId, "userId");
    }
}
