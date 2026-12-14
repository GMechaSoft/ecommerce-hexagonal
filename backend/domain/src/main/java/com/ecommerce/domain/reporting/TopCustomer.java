package com.ecommerce.domain.reporting;

import com.ecommerce.domain.identity.Email;
import com.ecommerce.domain.identity.UserId;
import java.math.BigDecimal;

/**
 * Read model: a customer and how often they bought.
 *
 * @param totalSpent the sum of their order totals, after discounts
 */
public record TopCustomer(UserId customerId, Email email, String fullName, long orders, BigDecimal totalSpent) {
}
