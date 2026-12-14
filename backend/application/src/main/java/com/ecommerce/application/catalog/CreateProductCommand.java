package com.ecommerce.application.catalog;

import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.shared.Preconditions;
import java.math.BigDecimal;
import org.jspecify.annotations.Nullable;

public record CreateProductCommand(UserId requestedBy, String sku, String name, @Nullable String description,
                                   String category, BigDecimal price, int initialStock) {

    public CreateProductCommand {
        Preconditions.requireValue(requestedBy, "requestedBy");
        Preconditions.requireText(sku, "sku");
        Preconditions.requireText(name, "name");
        Preconditions.requireText(category, "category");
        Preconditions.requireValue(price, "price");
    }
}
