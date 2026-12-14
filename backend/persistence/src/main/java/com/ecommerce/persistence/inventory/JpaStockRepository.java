package com.ecommerce.persistence.inventory;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.inventory.StockLevel;
import com.ecommerce.domain.inventory.StockRepository;
import com.ecommerce.domain.shared.Quantity;
import jakarta.persistence.EntityManager;

/**
 * {@link StockRepository} with bulk updates. The database locks the row while it updates it, and
 * a second transaction waits and then evaluates the condition again against the committed value,
 * so two sales can never take the same unit. Changes need the caller's transaction.
 */
public class JpaStockRepository implements StockRepository {

    private static final String INCREASE =
            "UPDATE InventoryItemEntity i SET i.stock = i.stock + :quantity"
                    + " WHERE i.productId = :productId AND i.stock <= " + StockLevel.MAX_UNITS + " - :quantity";

    private static final String DECREASE =
            "UPDATE InventoryItemEntity i SET i.stock = i.stock - :quantity"
                    + " WHERE i.productId = :productId AND i.stock >= :quantity";

    private final EntityManager entityManager;

    public JpaStockRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public void register(ProductId productId, StockLevel initial) {
        entityManager.persist(new InventoryItemEntity(productId.value(), initial.units()));
    }

    @Override
    public boolean increase(ProductId productId, Quantity quantity) {
        return update(INCREASE, productId, quantity) == 1;
    }

    @Override
    public boolean decrease(ProductId productId, Quantity quantity) {
        return update(DECREASE, productId, quantity) == 1;
    }

    private int update(String statement, ProductId productId, Quantity quantity) {
        return entityManager.createQuery(statement)
                .setParameter("productId", productId.value())
                .setParameter("quantity", quantity.units())
                .executeUpdate();
    }
}
