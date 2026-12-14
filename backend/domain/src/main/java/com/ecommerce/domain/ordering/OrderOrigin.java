package com.ecommerce.domain.ordering;

/** Who chose the products of an order. */
public enum OrderOrigin {
    /** The customer chose the products and quantities. */
    MANUAL,
    /** The system chose them: a random order (docs/requirements.md). */
    RANDOM
}
