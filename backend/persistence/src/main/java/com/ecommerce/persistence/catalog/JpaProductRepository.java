package com.ecommerce.persistence.catalog;

import com.ecommerce.domain.catalog.Product;
import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.catalog.ProductRepository;
import com.ecommerce.domain.catalog.Sku;
import jakarta.persistence.EntityManager;
import java.util.Optional;

/** {@link ProductRepository} on JPA, through the {@link EntityManager}. */
public class JpaProductRepository implements ProductRepository {

    private final EntityManager entityManager;

    public JpaProductRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public Optional<Product> findById(ProductId id) {
        return Optional.ofNullable(entityManager.find(ProductEntity.class, id.value())).map(ProductMapper::toDomain);
    }

    @Override
    public boolean existsBySku(Sku sku) {
        return !entityManager.createQuery("SELECT p.id FROM ProductEntity p WHERE p.sku = :sku", Object.class)
                .setParameter("sku", sku.value())
                .setMaxResults(1)
                .getResultList()
                .isEmpty();
    }

    /** Inserts a new row, or copies the changes into the managed one (ADR 0004). */
    @Override
    public void save(Product product) {
        var managed = entityManager.find(ProductEntity.class, product.id().value());
        if (managed == null) {
            entityManager.persist(ProductMapper.toEntity(product));
        } else {
            ProductMapper.copyInto(product, managed);
        }
    }
}
