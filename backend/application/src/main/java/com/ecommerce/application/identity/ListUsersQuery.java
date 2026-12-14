package com.ecommerce.application.identity;

import com.ecommerce.domain.shared.PageRequest;
import com.ecommerce.domain.shared.Preconditions;

public record ListUsersQuery(PageRequest pageRequest) {

    public ListUsersQuery {
        Preconditions.requireValue(pageRequest, "pageRequest");
    }
}
