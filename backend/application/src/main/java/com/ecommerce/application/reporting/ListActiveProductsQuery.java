package com.ecommerce.application.reporting;

import com.ecommerce.domain.shared.PageRequest;
import com.ecommerce.domain.shared.Preconditions;

public record ListActiveProductsQuery(PageRequest pageRequest) {

    public ListActiveProductsQuery {
        Preconditions.requireValue(pageRequest, "pageRequest");
    }
}
