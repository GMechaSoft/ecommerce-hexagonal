package com.ecommerce.domain.identity;

/** What a user may do. Fixed when the user is created (docs/requirements.md). */
public enum Role {
    /** Manages the catalog, the inventory, the users and the reports. */
    ADMIN,
    /** Buys. */
    CUSTOMER
}
