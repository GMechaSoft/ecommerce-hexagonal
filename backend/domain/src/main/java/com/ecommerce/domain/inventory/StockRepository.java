package com.ecommerce.domain.inventory;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.shared.Quantity;

/**
 * Changes the stock of products (ADR 0004). There is deliberately no way to set an absolute
 * value: writing a level computed from an earlier read would lose concurrent sales.
 */
public interface StockRepository {

    /** Starts tracking a new product with its initial stock. */
    void register(ProductId productId, StockLevel initial);

    /**
     * Adds units only if the result stays within {@link StockLevel#MAX_UNITS}, in a single atomic
     * step.
     *
     * @return {@code false}, changing nothing, when the limit would be exceeded or the product
     *     has no stock registered
     */
    boolean increase(ProductId productId, Quantity quantity);

    /**
     * Removes units only if enough are available, checking and subtracting in a single atomic
     * step.
     *
     * @return {@code false}, changing nothing, when the stock is lower than the quantity
     */
    boolean decrease(ProductId productId, Quantity quantity);
}
