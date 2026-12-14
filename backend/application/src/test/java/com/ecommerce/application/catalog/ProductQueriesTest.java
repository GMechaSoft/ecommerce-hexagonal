package com.ecommerce.application.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.application.support.InMemoryProductRepository;
import com.ecommerce.domain.catalog.Product;
import com.ecommerce.domain.catalog.ProductSearchCriteria;
import com.ecommerce.domain.catalog.ProductSearchReader;
import com.ecommerce.domain.catalog.ProductSort;
import com.ecommerce.domain.catalog.ProductStatus;
import com.ecommerce.domain.catalog.ProductSummary;
import com.ecommerce.domain.shared.Page;
import com.ecommerce.domain.shared.PageRequest;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProductQueriesTest {

    private final InMemoryProductRepository products = new InMemoryProductRepository();
    private final Product laptop = products.add(CatalogFixtures.product("LAP-1"));

    @Test
    void getsAnActiveProductForAnybody() {
        var result = new GetProductHandler(products).handle(new GetProductQuery(laptop.id(), false));

        assertThat(result.id()).isEqualTo(laptop.id());
    }

    @Test
    void hidesAnInactiveProductFromCallersWhoMayNotSeeIt() {
        laptop.deactivate();
        var handler = new GetProductHandler(products);

        assertThatThrownBy(() -> handler.handle(new GetProductQuery(laptop.id(), false)))
                .isInstanceOf(ProductNotFoundException.class);
        assertThat(handler.handle(new GetProductQuery(laptop.id(), true)).active()).isFalse();
    }

    @Test
    void searchIsRestrictedToActiveProductsForCallersWhoMayNotSeeTheRest() {
        var reader = new CapturingReader();
        var criteria = new ProductSearchCriteria(null, null, null, null, ProductStatus.INACTIVE, ProductSort.NAME);

        new SearchProductsHandler(reader).handle(new SearchProductsQuery(criteria, new PageRequest(0, 10), false));

        assertThat(reader.received).singleElement()
                .satisfies(received -> assertThat(received.status()).isEqualTo(ProductStatus.ACTIVE));
    }

    @Test
    void searchKeepsTheRequestedStatusForAdministrators() {
        var reader = new CapturingReader();
        var criteria = new ProductSearchCriteria(null, null, null, null, ProductStatus.INACTIVE, ProductSort.NAME);

        new SearchProductsHandler(reader).handle(new SearchProductsQuery(criteria, new PageRequest(0, 10), true));

        assertThat(reader.received).singleElement()
                .satisfies(received -> assertThat(received.status()).isEqualTo(ProductStatus.INACTIVE));
    }

    @Test
    void searchConvertsReadModelsIntoResults() {
        var summary = new ProductSummary(laptop.id(), laptop.sku(), laptop.name(), null, laptop.category(),
                laptop.price(), true, laptop.createdAt());
        ProductSearchReader reader = (criteria, page) -> Page.of(List.of(summary), page, 1);
        var criteria = new ProductSearchCriteria(null, null, null, null, ProductStatus.ACTIVE, ProductSort.NAME);

        var page = new SearchProductsHandler(reader).handle(new SearchProductsQuery(criteria, new PageRequest(0, 10), false));

        assertThat(page.items()).singleElement().satisfies(result -> {
            assertThat(result.sku()).isEqualTo("LAP-1");
            assertThat(result.price()).isEqualByComparingTo("100");
        });
    }

    private static final class CapturingReader implements ProductSearchReader {

        final List<ProductSearchCriteria> received = new ArrayList<>();

        @Override
        public Page<ProductSummary> search(ProductSearchCriteria criteria, PageRequest pageRequest) {
            received.add(criteria);
            return Page.of(List.of(), pageRequest, 0);
        }
    }
}
