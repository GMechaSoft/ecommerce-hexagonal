package com.ecommerce.domain.catalog;

import com.ecommerce.domain.shared.Page;
import com.ecommerce.domain.shared.PageRequest;

/**
 * Searches products without loading aggregates (ADR 0005): the adapter filters, sorts and
 * paginates in the database.
 */
public interface ProductSearchReader {

    Page<ProductSummary> search(ProductSearchCriteria criteria, PageRequest pageRequest);
}
