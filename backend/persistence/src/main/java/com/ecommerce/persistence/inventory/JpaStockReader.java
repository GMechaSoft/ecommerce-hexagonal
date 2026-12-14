package com.ecommerce.persistence.inventory;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.catalog.Sku;
import com.ecommerce.domain.inventory.StockLevel;
import com.ecommerce.domain.inventory.StockReader;
import com.ecommerce.domain.inventory.StockSummary;
import com.ecommerce.domain.shared.Page;
import com.ecommerce.domain.shared.PageRequest;
import jakarta.persistence.EntityManager;
import java.util.Optional;

/** {@link StockReader} with JPQL projections that join stock and product (ADR 0005). */
public class JpaStockReader implements StockReader {

    private static final String SELECT = "SELECT i.productId, p.sku, p.name, p.active, i.stock"
            + " FROM InventoryItemEntity i JOIN ProductEntity p ON p.id = i.productId";

    private final EntityManager entityManager;

    public JpaStockReader(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public Optional<StockSummary> findByProductId(ProductId productId) {
        return entityManager.createQuery(SELECT + " WHERE i.productId = :productId", StockRow.class)
                .setParameter("productId", productId.value())
                .getResultList()
                .stream()
                .findFirst()
                .map(JpaStockReader::toSummary);
    }

    @Override
    public Page<StockSummary> list(PageRequest pageRequest) {
        var rows = entityManager.createQuery(SELECT + " ORDER BY lower(p.name), p.id", StockRow.class)
                .setFirstResult(Math.toIntExact(pageRequest.offset()))
                .setMaxResults(pageRequest.size())
                .getResultList();
        var total = entityManager.createQuery("SELECT count(i) FROM InventoryItemEntity i", Long.class)
                .getSingleResult();
        return Page.of(rows.stream().map(JpaStockReader::toSummary).toList(), pageRequest, total);
    }

    private static StockSummary toSummary(StockRow row) {
        return new StockSummary(new ProductId(row.productId()), new Sku(row.sku()), row.name(), row.active(),
                new StockLevel(row.stock()));
    }
}
