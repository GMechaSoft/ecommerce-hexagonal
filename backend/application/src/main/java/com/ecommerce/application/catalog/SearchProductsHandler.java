package com.ecommerce.application.catalog;

import com.ecommerce.domain.catalog.ProductSearchReader;
import com.ecommerce.domain.shared.Page;
import org.springframework.transaction.annotation.Transactional;

/** Searches through the read port (ADR 0005), never through the repository. */
public class SearchProductsHandler {

    private final ProductSearchReader reader;

    public SearchProductsHandler(ProductSearchReader reader) {
        this.reader = reader;
    }

    @Transactional(readOnly = true)
    public Page<ProductResult> handle(SearchProductsQuery query) {
        var criteria = query.includeInactive() ? query.criteria() : query.criteria().activeOnly();
        return reader.search(criteria, query.pageRequest()).map(ProductResult::from);
    }
}
