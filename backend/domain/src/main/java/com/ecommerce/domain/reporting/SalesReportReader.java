package com.ecommerce.domain.reporting;

import com.ecommerce.domain.shared.Page;
import com.ecommerce.domain.shared.PageRequest;
import java.util.List;

/** Read port for the reports (ADR 0005): the database filters, groups, sorts and limits. */
public interface SalesReportReader {

    /** Active products with their stock, ordered by name. */
    Page<ActiveProduct> activeProducts(PageRequest pageRequest);

    /**
     * The products with the most units sold over all time. Ties go to the higher revenue, then
     * to the SKU, so the result is always the same.
     */
    List<TopSellingProduct> topSellingProducts(int limit);

    /**
     * The customers with the most orders over all time. Ties go to the one who spent more, then
     * to the email.
     */
    List<TopCustomer> topCustomers(int limit);
}
