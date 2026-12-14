package com.ecommerce.application.catalog;

import com.ecommerce.domain.catalog.ProductSearchCriteria;
import com.ecommerce.domain.shared.PageRequest;
import com.ecommerce.domain.shared.Preconditions;

/**
 * @param includeInactive whether the caller may see inactive products; when {@code false} the
 *                        search is restricted to active products whatever status it asks for
 */
public record SearchProductsQuery(ProductSearchCriteria criteria, PageRequest pageRequest, boolean includeInactive) {

    public SearchProductsQuery {
        Preconditions.requireValue(criteria, "criteria");
        Preconditions.requireValue(pageRequest, "pageRequest");
    }
}
