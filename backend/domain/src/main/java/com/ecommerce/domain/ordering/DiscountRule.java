package com.ecommerce.domain.ordering;

/** The discount rules of docs/requirements.md. Each only applies inside the promotion dates. */
public enum DiscountRule {
    /** The order was placed inside the configured dates. */
    PROMOTION_PERIOD,
    /** The system chose the products and quantities. */
    RANDOM_ORDER,
    /** The customer placed at least N orders in the last D days. */
    FREQUENT_CUSTOMER
}
