package com.ecommerce.persistence.ordering;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Row of {@code order_discount}. */
@Embeddable
class OrderDiscountEmbeddable {

    @Column(nullable = false, length = 30)
    String rule;

    @Column(nullable = false)
    int percentage;

    protected OrderDiscountEmbeddable() {
    }

    OrderDiscountEmbeddable(String rule, int percentage) {
        this.rule = rule;
        this.percentage = percentage;
    }
}
