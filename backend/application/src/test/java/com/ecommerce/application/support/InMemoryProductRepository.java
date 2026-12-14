package com.ecommerce.application.support;

import com.ecommerce.domain.catalog.Product;
import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.catalog.ProductRepository;
import com.ecommerce.domain.catalog.Sku;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Fake of the product repository, shared by the catalog and ordering handler tests. */
public final class InMemoryProductRepository implements ProductRepository {

    private final Map<ProductId, Product> products = new LinkedHashMap<>();
    public int saves;

    public Product add(Product product) {
        products.put(product.id(), product);
        return product;
    }

    @Override
    public Optional<Product> findById(ProductId id) {
        return Optional.ofNullable(products.get(id));
    }

    @Override
    public boolean existsBySku(Sku sku) {
        return products.values().stream().anyMatch(p -> p.sku().equals(sku));
    }

    @Override
    public void save(Product product) {
        saves++;
        products.put(product.id(), product);
    }
}
