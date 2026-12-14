package com.ecommerce.persistence.catalog;

import com.ecommerce.domain.catalog.Product;
import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.catalog.Sku;
import com.ecommerce.domain.shared.Money;

/** Hand-written mapping between the domain product and its row (ADR 0004). Stateless. */
final class ProductMapper {

    private ProductMapper() {
    }

    static Product toDomain(ProductEntity entity) {
        return Product.reconstitute(
                new ProductId(entity.id),
                new Sku(entity.sku),
                entity.name,
                entity.description,
                entity.category,
                new Money(entity.price),
                entity.active,
                entity.createdAt);
    }

    static ProductEntity toEntity(Product product) {
        var entity = new ProductEntity();
        entity.id = product.id().value();
        entity.sku = product.sku().value();
        entity.createdAt = product.createdAt();
        copyInto(product, entity);
        return entity;
    }

    /** Copies the editable data into a managed row, keeping its id, SKU, creation time and version. */
    static void copyInto(Product product, ProductEntity entity) {
        entity.name = product.name();
        entity.description = product.description();
        entity.category = product.category();
        entity.price = product.price().amount();
        entity.active = product.isActive();
    }
}
