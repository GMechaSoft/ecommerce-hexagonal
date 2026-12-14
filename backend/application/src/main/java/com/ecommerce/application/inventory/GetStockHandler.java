package com.ecommerce.application.inventory;

import com.ecommerce.domain.inventory.StockReader;
import org.springframework.transaction.annotation.Transactional;

public class GetStockHandler {

    private final StockReader reader;

    public GetStockHandler(StockReader reader) {
        this.reader = reader;
    }

    @Transactional(readOnly = true)
    public StockResult handle(GetStockQuery query) {
        return reader.findByProductId(query.productId())
                .map(StockResult::from)
                .orElseThrow(() -> new StockNotFoundException(query.productId()));
    }
}
