package com.ecommerce.domain.reporting;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.catalog.Sku;
import java.math.BigDecimal;

/**
 * Read model: a product and how much of it was sold. Inactive products are included, since
 * their sales still happened.
 *
 * @param revenue the sum of quantity × unit price of its lines, before each order's discount,
 *                which applies to the whole order and not to a line. A plain number because a
 *                sum may exceed {@link com.ecommerce.domain.shared.Money#MAX}
 */
public record TopSellingProduct(ProductId productId, Sku sku, String name, boolean active, long unitsSold,
                                long orders, BigDecimal revenue) {
}
