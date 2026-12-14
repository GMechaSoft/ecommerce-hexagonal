package com.ecommerce.application.reporting;

import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.reporting.TopCustomer;
import java.math.BigDecimal;

/** @param rank position in the report, from 1 */
public record TopCustomerResult(int rank, UserId customerId, String email, String fullName, long orders,
                                BigDecimal totalSpent) {

    static TopCustomerResult from(int rank, TopCustomer customer) {
        return new TopCustomerResult(rank, customer.customerId(), customer.email().value(), customer.fullName(),
                customer.orders(), customer.totalSpent());
    }
}
