package com.ecommerce.application.catalog;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.shared.Preconditions;
import java.math.BigDecimal;
import org.jspecify.annotations.Nullable;

/** Replaces the editable data of a product. The SKU cannot change. */
public record UpdateProductCommand(UserId requestedBy, ProductId productId, String name, @Nullable String description,
                                   String category, BigDecimal price) {

    public UpdateProductCommand {
        Preconditions.requireValue(requestedBy, "requestedBy");
        Preconditions.requireValue(productId, "productId");
        Preconditions.requireText(name, "name");
        Preconditions.requireText(category, "category");
        Preconditions.requireValue(price, "price");
    }
}
