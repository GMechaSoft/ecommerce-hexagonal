package com.ecommerce.persistence.ordering;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.catalog.Sku;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.ordering.AppliedDiscount;
import com.ecommerce.domain.ordering.DiscountRule;
import com.ecommerce.domain.ordering.Order;
import com.ecommerce.domain.ordering.OrderLine;
import com.ecommerce.domain.ordering.OrderOrigin;
import com.ecommerce.domain.shared.Money;
import com.ecommerce.domain.shared.Percentage;
import com.ecommerce.domain.shared.Quantity;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrderMapperTest {

    @Test
    void roundTripKeepsEveryFieldAndTheLineOrder() {
        var order = Order.create(UserId.newId(), OrderOrigin.RANDOM,
                List.of(new OrderLine(ProductId.newId(), new Sku("MOU-1"), "Mouse", new Quantity(2), Money.of("10.25")),
                        new OrderLine(ProductId.newId(), new Sku("PAD-1"), "Pad", new Quantity(1), Money.of("3.00"))),
                List.of(new AppliedDiscount(DiscountRule.PROMOTION_PERIOD, new Percentage(10)),
                        new AppliedDiscount(DiscountRule.RANDOM_ORDER, new Percentage(50))),
                Instant.parse("2026-12-14T10:00:00Z"));

        var back = OrderMapper.toDomain(OrderMapper.toEntity(order));

        assertThat(back).usingRecursiveComparison().isEqualTo(order);
    }
}
