/**
 * Ordering: customer orders and the discount policy. Orders are immutable once placed; their
 * prices are copied from the catalog so that later edits never change them.
 */
@NullMarked
package com.ecommerce.domain.ordering;

import org.jspecify.annotations.NullMarked;
