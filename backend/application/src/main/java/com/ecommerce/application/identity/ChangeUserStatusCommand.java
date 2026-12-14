package com.ecommerce.application.identity;

import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.shared.Preconditions;

/** An administrator enables or disables a user. */
public record ChangeUserStatusCommand(UserId requestedBy, UserId userId, boolean enabled) {

    public ChangeUserStatusCommand {
        Preconditions.requireValue(requestedBy, "requestedBy");
        Preconditions.requireValue(userId, "userId");
    }
}
