package com.ecommerce.domain.audit;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.ordering.OrderId;
import com.ecommerce.domain.shared.Preconditions;

/** The resource an action was performed on: a type and an id, always together. */
public record AuditTarget(String type, String id) {

    public static final String USER = "USER";
    public static final String PRODUCT = "PRODUCT";
    public static final String ORDER = "ORDER";

    public AuditTarget {
        type = Preconditions.requireText(type, "targetType", 50);
        id = Preconditions.requireText(id, "targetId", 100);
    }

    public static AuditTarget user(UserId userId) {
        return new AuditTarget(USER, userId.toString());
    }

    public static AuditTarget product(ProductId productId) {
        return new AuditTarget(PRODUCT, productId.toString());
    }

    public static AuditTarget order(OrderId orderId) {
        return new AuditTarget(ORDER, orderId.toString());
    }
}
