package com.ecommerce.application.ordering;

import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.shared.PageRequest;
import com.ecommerce.domain.shared.Preconditions;

/**
 * @param asAdministrator whether the caller lists every order instead of only their own
 */
public record ListOrdersQuery(UserId requestedBy, boolean asAdministrator, PageRequest pageRequest) {

    public ListOrdersQuery {
        Preconditions.requireValue(requestedBy, "requestedBy");
        Preconditions.requireValue(pageRequest, "pageRequest");
    }
}
