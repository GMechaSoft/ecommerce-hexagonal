package com.ecommerce.domain.inventory;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.shared.Page;
import com.ecommerce.domain.shared.PageRequest;
import java.util.Optional;

/** Read port for stock together with the product it belongs to (ADR 0005). */
public interface StockReader {

    Optional<StockSummary> findByProductId(ProductId productId);

    /** Every product, inactive ones included, ordered by name. */
    Page<StockSummary> list(PageRequest pageRequest);
}
