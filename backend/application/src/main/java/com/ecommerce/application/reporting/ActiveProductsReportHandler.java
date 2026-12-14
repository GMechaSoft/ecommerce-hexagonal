package com.ecommerce.application.reporting;

import com.ecommerce.domain.reporting.SalesReportReader;
import com.ecommerce.domain.shared.Page;
import org.springframework.transaction.annotation.Transactional;

public class ActiveProductsReportHandler {

    private final SalesReportReader reader;

    public ActiveProductsReportHandler(SalesReportReader reader) {
        this.reader = reader;
    }

    @Transactional(readOnly = true)
    public Page<ActiveProductResult> handle(ListActiveProductsQuery query) {
        return reader.activeProducts(query.pageRequest()).map(ActiveProductResult::from);
    }
}
