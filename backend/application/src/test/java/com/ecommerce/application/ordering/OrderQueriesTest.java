package com.ecommerce.application.ordering;

import static com.ecommerce.application.ordering.OrderingFixtures.CUSTOMER;
import static com.ecommerce.application.ordering.OrderingFixtures.NOW;
import static com.ecommerce.application.ordering.OrderingFixtures.pastOrder;
import static com.ecommerce.application.ordering.OrderingFixtures.product;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.ordering.Order;
import com.ecommerce.domain.ordering.OrderId;
import com.ecommerce.domain.shared.PageRequest;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class OrderQueriesTest {

    private static final UserId OTHER_CUSTOMER = UserId.newId();
    private static final UserId ADMIN = UserId.newId();

    private final InMemoryOrders orders = new InMemoryOrders();
    private final GetOrderHandler getOrder = new GetOrderHandler(orders);
    private final ListOrdersHandler listOrders = new ListOrdersHandler(orders);

    private final Order older = placed(CUSTOMER, Duration.ofDays(2));
    private final Order newer = placed(CUSTOMER, Duration.ofDays(1));
    private final Order othersOrder = placed(OTHER_CUSTOMER, Duration.ofHours(1));

    @Test
    void aCustomerSeesTheirOwnOrder() {
        assertThat(getOrder.handle(new GetOrderQuery(older.id(), CUSTOMER, false)).id()).isEqualTo(older.id());
    }

    @Test
    void anotherCustomersOrderDoesNotExistForThem() {
        assertThatThrownBy(() -> getOrder.handle(new GetOrderQuery(othersOrder.id(), CUSTOMER, false)))
                .isInstanceOf(OrderNotFoundException.class);
        assertThatThrownBy(() -> getOrder.handle(new GetOrderQuery(OrderId.newId(), CUSTOMER, false)))
                .isInstanceOf(OrderNotFoundException.class);
    }

    @Test
    void anAdministratorSeesAnyOrder() {
        assertThat(getOrder.handle(new GetOrderQuery(othersOrder.id(), ADMIN, true)).id()).isEqualTo(othersOrder.id());
    }

    @Test
    void aCustomerListsOnlyTheirOrdersMostRecentFirst() {
        var page = listOrders.handle(new ListOrdersQuery(CUSTOMER, false, new PageRequest(0, 10)));

        assertThat(page.items()).extracting(OrderResult::id).containsExactly(newer.id(), older.id());
        assertThat(page.totalItems()).isEqualTo(2);
    }

    @Test
    void anAdministratorListsEveryOrder() {
        var page = listOrders.handle(new ListOrdersQuery(ADMIN, true, new PageRequest(0, 10)));

        assertThat(page.items()).extracting(OrderResult::id).containsExactly(othersOrder.id(), newer.id(), older.id());
    }

    private Order placed(UserId customer, Duration ago) {
        var order = pastOrder(customer, product("LAP-1", "10.00"), NOW.minus(ago));
        orders.add(order);
        return order;
    }
}
