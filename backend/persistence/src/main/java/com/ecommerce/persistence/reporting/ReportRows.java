package com.ecommerce.persistence.reporting;

import java.math.BigDecimal;
import java.util.UUID;

/** Projections of the report queries. */
final class ReportRows {

    private ReportRows() {
    }

    record ActiveProductRow(UUID productId, String sku, String name, String category, BigDecimal price, int stock) {
    }

    record TopSellingProductRow(UUID productId, String sku, String name, boolean active, long unitsSold, long orders,
                                BigDecimal revenue) {
    }

    record TopCustomerRow(UUID customerId, String email, String fullName, long orders, BigDecimal totalSpent) {
    }
}
