package com.ecommerce.application.inventory;

import com.ecommerce.domain.shared.PageRequest;
import com.ecommerce.domain.shared.Preconditions;

public record ListStockQuery(PageRequest pageRequest) {

    public ListStockQuery {
        Preconditions.requireValue(pageRequest, "pageRequest");
    }
}
