package com.ecommerce.domain.ordering;

import java.util.List;

/** Read port over catalog and inventory for random orders (ADR 0005). */
public interface OrderableProductReader {

    /**
     * Up to {@code count} different active products with stock, chosen at random by the
     * database. Fewer, or none, when there are not that many.
     */
    List<OrderableProduct> pickRandom(int count);
}
