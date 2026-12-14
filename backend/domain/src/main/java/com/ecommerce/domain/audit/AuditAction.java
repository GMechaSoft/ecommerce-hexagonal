package com.ecommerce.domain.audit;

/** Business actions that are audited. Each feature adds its own. */
public enum AuditAction {
    USER_REGISTERED,
    USER_CREATED,
    USER_ENABLED,
    USER_DISABLED,
    LOGIN_SUCCEEDED,
    LOGIN_FAILED,
    PRODUCT_CREATED,
    PRODUCT_UPDATED,
    PRODUCT_ACTIVATED,
    PRODUCT_DEACTIVATED,
    STOCK_ADJUSTED,
    ORDER_PLACED
}
