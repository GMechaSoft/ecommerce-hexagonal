package com.ecommerce.domain.catalog;

/** Orders for search results. Every order ends with the id, so pages are stable. */
public enum ProductSort {
    NAME,
    PRICE_ASC,
    PRICE_DESC,
    NEWEST
}
