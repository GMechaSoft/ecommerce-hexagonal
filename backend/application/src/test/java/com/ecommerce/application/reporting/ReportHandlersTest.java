package com.ecommerce.application.reporting;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.ecommerce.domain.catalog.ProductId;
import com.ecommerce.domain.catalog.Sku;
import com.ecommerce.domain.identity.Email;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.inventory.StockLevel;
import com.ecommerce.domain.reporting.ActiveProduct;
import com.ecommerce.domain.reporting.SalesReportReader;
import com.ecommerce.domain.reporting.TopCustomer;
import com.ecommerce.domain.reporting.TopSellingProduct;
import com.ecommerce.domain.shared.Money;
import com.ecommerce.domain.shared.Page;
import com.ecommerce.domain.shared.PageRequest;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReportHandlersTest {

    private final List<Integer> limits = new ArrayList<>();
    private final StubReader reader = new StubReader();

    @Test
    void listsActiveProductsAsResults() {
        var product = new ActiveProduct(ProductId.newId(), new Sku("LAP-1"), "Laptop", "Computers",
                Money.of("10.00"), new StockLevel(4));
        reader.activeProducts = List.of(product);

        var page = new ActiveProductsReportHandler(reader).handle(new ListActiveProductsQuery(new PageRequest(0, 20)));

        assertThat(page.items()).containsExactly(new ActiveProductResult(product.productId(), "LAP-1", "Laptop",
                "Computers", new BigDecimal("10.00"), 4));
    }

    @Test
    void ranksTheTopSellingProductsInTheReadersOrder() {
        var first = topProduct("LAP-1", 10);
        var second = topProduct("MOU-1", 3);
        reader.topProducts = List.of(first, second);

        var top = new TopSellingProductsHandler(reader).handle();

        assertThat(limits).containsExactly(5);
        assertThat(top).extracting(TopSellingProductResult::rank, TopSellingProductResult::sku)
                .containsExactly(tuple(1, "LAP-1"),
                        tuple(2, "MOU-1"));
    }

    @Test
    void ranksTheTopCustomers() {
        var customer = new TopCustomer(UserId.newId(), new Email("ana@example.com"), "Ana", 4, new BigDecimal("90.00"));
        reader.topCustomers = List.of(customer);

        var top = new TopCustomersHandler(reader).handle();

        assertThat(limits).containsExactly(5);
        assertThat(top).containsExactly(new TopCustomerResult(1, customer.customerId(), "ana@example.com", "Ana", 4,
                new BigDecimal("90.00")));
    }

    @Test
    void anEmptyTopIsAnEmptyList() {
        assertThat(new TopCustomersHandler(reader).handle()).isEmpty();
    }

    private static TopSellingProduct topProduct(String sku, long units) {
        return new TopSellingProduct(ProductId.newId(), new Sku(sku), "Product", true, units, 1, BigDecimal.TEN);
    }

    private final class StubReader implements SalesReportReader {

        List<ActiveProduct> activeProducts = List.of();
        List<TopSellingProduct> topProducts = List.of();
        List<TopCustomer> topCustomers = List.of();

        @Override
        public Page<ActiveProduct> activeProducts(PageRequest pageRequest) {
            return Page.of(activeProducts, pageRequest, activeProducts.size());
        }

        @Override
        public List<TopSellingProduct> topSellingProducts(int limit) {
            limits.add(limit);
            return topProducts;
        }

        @Override
        public List<TopCustomer> topCustomers(int limit) {
            limits.add(limit);
            return topCustomers;
        }
    }
}
