package com.ecommerce.application.reporting;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.reporting.TopSellingProduct;
import java.math.BigDecimal;

/** @param rank position in the report, from 1 */
public record TopSellingProductResult(int rank, ProductId productId, String sku, String name, boolean active,
                                      long unitsSold, long orders, BigDecimal revenue) {

    static TopSellingProductResult from(int rank, TopSellingProduct product) {
        return new TopSellingProductResult(rank, product.productId(), product.sku().value(), product.name(),
                product.active(), product.unitsSold(), product.orders(), product.revenue());
    }
}
