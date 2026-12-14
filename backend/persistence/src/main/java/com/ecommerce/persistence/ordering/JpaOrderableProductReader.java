package com.ecommerce.persistence.ordering;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.inventory.StockLevel;
import com.ecommerce.domain.ordering.OrderableProduct;
import com.ecommerce.domain.ordering.OrderableProductReader;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;
import java.util.List;
import java.util.UUID;
import org.hibernate.Session;

/**
 * {@link OrderableProductReader} in SQL (ADR 0005). Native because JPQL has no random order;
 * PostgreSQL's {@code random()} sorts the candidates, which is enough for a demo catalog.
 */
public class JpaOrderableProductReader implements OrderableProductReader {

    private static final String PICK_RANDOM = """
            SELECT i.product_id AS product_id, i.stock AS stock
            FROM inventory_item i JOIN product p ON p.id = i.product_id
            WHERE p.active AND i.stock > 0
            ORDER BY random()
            LIMIT :count""";

    private final EntityManager entityManager;

    public JpaOrderableProductReader(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public List<OrderableProduct> pickRandom(int count) {
        return entityManager.unwrap(Session.class)
                .createNativeQuery(PICK_RANDOM, Tuple.class)
                .setParameter("count", count)
                .getResultList()
                .stream()
                .map(row -> new OrderableProduct(new ProductId(row.get("product_id", UUID.class)),
                        new StockLevel(row.get("stock", Integer.class))))
                .toList();
    }
}
