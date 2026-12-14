package com.ecommerce.persistence.inventory;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/**
 * Row of {@code inventory_item}. It is only inserted through JPA; every later change is a bulk
 * update in {@link JpaStockRepository}, so it has no setters and no {@code @Version}.
 */
@Entity
@Table(name = "inventory_item")
class InventoryItemEntity {

    @Id
    @Column(name = "product_id")
    UUID productId;

    int stock;

    protected InventoryItemEntity() {
    }

    InventoryItemEntity(UUID productId, int stock) {
        this.productId = productId;
        this.stock = stock;
    }
}
