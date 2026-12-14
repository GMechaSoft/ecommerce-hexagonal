package com.ecommerce.application.inventory;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.inventory.AdjustmentType;
import com.ecommerce.domain.shared.Preconditions;

public record AdjustStockCommand(UserId requestedBy, ProductId productId, AdjustmentType type, int quantity) {

    public AdjustStockCommand {
        Preconditions.requireValue(requestedBy, "requestedBy");
        Preconditions.requireValue(productId, "productId");
        Preconditions.requireValue(type, "type");
    }
}
