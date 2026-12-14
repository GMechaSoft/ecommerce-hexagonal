package com.ecommerce.persistence.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.domain.catalog.Product;
import com.ecommerce.domain.catalog.ProductRepository;
import com.ecommerce.domain.catalog.ProductSearchCriteria;
import com.ecommerce.domain.catalog.ProductSearchReader;
import com.ecommerce.domain.catalog.ProductSort;
import com.ecommerce.domain.catalog.ProductStatus;
import com.ecommerce.domain.catalog.ProductSummary;
import com.ecommerce.domain.catalog.Sku;
import com.ecommerce.domain.shared.Money;
import com.ecommerce.domain.shared.PageRequest;
import com.ecommerce.persistence.AdaptersTestConfiguration;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import(AdaptersTestConfiguration.class)
class JpaProductSearchReaderTest {

    private static final PageRequest ALL = new PageRequest(0, 50);

    @Autowired
    private ProductRepository products;

    @Autowired
    private ProductSearchReader reader;

    @Autowired
    private TestEntityManager entityManager;

    @BeforeEach
    void addProducts() {
        add("LAP-1", "Laptop 13", "Light laptop for travel", "Computers", "999.00", 1, true);
        add("LAP-2", "Laptop 16", null, "Computers", "1499.00", 2, true);
        add("MOU-1", "Wireless mouse", "Fits any laptop", "Accessories", "25.50", 3, true);
        add("DSK-1", "Standing desk", "Desk with 100% oak top", "Home Office", "450.00", 4, true);
        add("OLD-1", "Old laptop", null, "Computers", "199.00", 5, false);
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void searchesTextInSkuNameAndDescriptionIgnoringCase() {
        assertThat(skus(criteria("LAPTOP", null, null, null, ProductStatus.ACTIVE)))
                .containsExactly("LAP-1", "LAP-2", "MOU-1");
        assertThat(skus(criteria("mou-", null, null, null, ProductStatus.ACTIVE))).containsExactly("MOU-1");
    }

    @Test
    void treatsWildcardsInTheTextLiterally() {
        assertThat(skus(criteria("100%", null, null, null, ProductStatus.ANY))).containsExactly("DSK-1");
        assertThat(skus(criteria("_", null, null, null, ProductStatus.ANY))).isEmpty();
    }

    @Test
    void filtersByCategoryIgnoringCase() {
        assertThat(skus(criteria(null, "home office", null, null, ProductStatus.ANY))).containsExactly("DSK-1");
    }

    @Test
    void filtersByAnInclusivePriceRange() {
        assertThat(skus(criteria(null, null, Money.of("25.50"), Money.of("999"), ProductStatus.ACTIVE)))
                .containsExactly("LAP-1", "DSK-1", "MOU-1");
    }

    @Test
    void filtersByStatus() {
        assertThat(skus(criteria(null, null, null, null, ProductStatus.INACTIVE))).containsExactly("OLD-1");
        assertThat(skus(criteria(null, null, null, null, ProductStatus.ANY))).hasSize(5);
    }

    @Test
    void combinesEveryFilter() {
        assertThat(skus(criteria("laptop", "computers", Money.of("500"), null, ProductStatus.ACTIVE)))
                .containsExactly("LAP-1", "LAP-2");
    }

    @Test
    void sortsByPriceOrByNewest() {
        assertThat(skus(sorted(ProductSort.PRICE_ASC))).containsExactly("MOU-1", "DSK-1", "LAP-1", "LAP-2");
        assertThat(skus(sorted(ProductSort.PRICE_DESC))).containsExactly("LAP-2", "LAP-1", "DSK-1", "MOU-1");
        assertThat(skus(sorted(ProductSort.NEWEST))).containsExactly("DSK-1", "MOU-1", "LAP-2", "LAP-1");
    }

    @Test
    void paginatesAndCountsAllMatches() {
        var page = reader.search(sorted(ProductSort.PRICE_ASC), new PageRequest(1, 3));

        assertThat(page.items()).extracting(summary -> summary.sku().value()).containsExactly("LAP-2");
        assertThat(page.totalItems()).isEqualTo(4);
        assertThat(page.totalPages()).isEqualTo(2);
    }

    @Test
    void returnsTheReadModelWithEveryField() {
        var found = reader.search(criteria("MOU-1", null, null, null, ProductStatus.ACTIVE), ALL).items();

        assertThat(found).singleElement().satisfies(summary -> {
            assertThat(summary.name()).isEqualTo("Wireless mouse");
            assertThat(summary.description()).isEqualTo("Fits any laptop");
            assertThat(summary.category()).isEqualTo("Accessories");
            assertThat(summary.price()).isEqualTo(Money.of("25.50"));
            assertThat(summary.active()).isTrue();
        });
    }

    private void add(String sku, String name, @Nullable String description, String category, String price,
                     int day, boolean active) {
        var product = Product.create(new Sku(sku), name, description, category, Money.of(price),
                Instant.parse("2026-12-0" + day + "T10:00:00Z"));
        if (!active) {
            product.deactivate();
        }
        products.save(product);
    }

    private static ProductSearchCriteria criteria(@Nullable String text, @Nullable String category,
                                                  @Nullable Money min, @Nullable Money max, ProductStatus status) {
        return new ProductSearchCriteria(text, category, min, max, status, ProductSort.NAME);
    }

    private static ProductSearchCriteria sorted(ProductSort sort) {
        return new ProductSearchCriteria(null, null, null, null, ProductStatus.ACTIVE, sort);
    }

    private List<String> skus(ProductSearchCriteria criteria) {
        return reader.search(criteria, ALL).items().stream().map(ProductSummary::sku).map(Sku::value).toList();
    }
}
