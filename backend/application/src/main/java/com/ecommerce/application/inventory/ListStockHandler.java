package com.ecommerce.application.inventory;

import com.ecommerce.domain.inventory.StockReader;
import com.ecommerce.domain.shared.Page;
import org.springframework.transaction.annotation.Transactional;

public class ListStockHandler {

    private final StockReader reader;

    public ListStockHandler(StockReader reader) {
        this.reader = reader;
    }

    @Transactional(readOnly = true)
    public Page<StockResult> handle(ListStockQuery query) {
        return reader.list(query.pageRequest()).map(StockResult::from);
    }
}
