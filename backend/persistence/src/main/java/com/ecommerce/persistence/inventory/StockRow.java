package com.ecommerce.persistence.inventory;

import java.util.UUID;

/** Projection of a stock query. */
record StockRow(UUID productId, String sku, String name, boolean active, int stock) {
}
