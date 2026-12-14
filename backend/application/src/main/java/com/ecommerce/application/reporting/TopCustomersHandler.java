package com.ecommerce.application.reporting;

import com.ecommerce.domain.reporting.SalesReportReader;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

/** The five customers with the most orders. */
public class TopCustomersHandler {

    private final SalesReportReader reader;

    public TopCustomersHandler(SalesReportReader reader) {
        this.reader = reader;
    }

    @Transactional(readOnly = true)
    public List<TopCustomerResult> handle() {
        return Ranking.rank(reader.topCustomers(Ranking.TOP_SIZE), TopCustomerResult::from);
    }
}
