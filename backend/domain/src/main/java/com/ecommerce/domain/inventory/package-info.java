/**
 * Inventory: the stock of each product. Stock changes only through atomic updates on
 * {@link com.ecommerce.domain.inventory.StockRepository}, never through an aggregate (ADR 0004).
 */
@NullMarked
package com.ecommerce.domain.inventory;

import org.jspecify.annotations.NullMarked;
