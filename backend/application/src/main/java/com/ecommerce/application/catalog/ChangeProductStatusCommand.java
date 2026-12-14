package com.ecommerce.application.catalog;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.shared.Preconditions;

/** Activates a product, or deactivates it: the catalog's "delete" (docs/requirements.md). */
public record ChangeProductStatusCommand(UserId requestedBy, ProductId productId, boolean active) {

    public ChangeProductStatusCommand {
        Preconditions.requireValue(requestedBy, "requestedBy");
        Preconditions.requireValue(productId, "productId");
    }
}
