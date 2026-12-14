package com.ecommerce.domain.catalog;

import java.util.Optional;

/** Stores products. Searching goes through {@link ProductSearchReader}. */
public interface ProductRepository {

    Optional<Product> findById(ProductId id);

    boolean existsBySku(Sku sku);

    /** Inserts a new product or updates a stored one. */
    void save(Product product);
}
