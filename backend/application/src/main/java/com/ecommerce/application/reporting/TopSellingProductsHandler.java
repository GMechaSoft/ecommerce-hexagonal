package com.ecommerce.application.reporting;

import com.ecommerce.domain.reporting.SalesReportReader;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

/** The five products with the most units sold. */
public class TopSellingProductsHandler {

    private final SalesReportReader reader;

    public TopSellingProductsHandler(SalesReportReader reader) {
        this.reader = reader;
    }

    @Transactional(readOnly = true)
    public List<TopSellingProductResult> handle() {
        return Ranking.rank(reader.topSellingProducts(Ranking.TOP_SIZE), TopSellingProductResult::from);
    }
}
