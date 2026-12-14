package com.ecommerce.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.ecommerce.domain.ordering.DiscountPolicy;
import com.ecommerce.domain.ordering.DiscountSettings;
import com.ecommerce.domain.ordering.Order;
import com.ecommerce.domain.ordering.OrderRepository;
import com.ecommerce.domain.reporting.SalesReportReader;
import com.ecommerce.domain.reporting.TopCustomer;
import com.ecommerce.domain.reporting.TopSellingProduct;
import com.ecommerce.domain.shared.PageRequest;
import com.ecommerce.domain.shared.Percentage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * The opt-in sample data ({@code db/sample}) against the real schema: every order must be what
 * the domain would have produced, and the stock must add up with what was sold.
 */
@DataJpaTest(properties = "spring.flyway.locations=classpath:db/migration,classpath:db/sample")
@Import(AdaptersTestConfiguration.class)
class SampleDataTest {

    /** The defaults of {@code app.ordering.discounts.*} (docs/requirements.md). */
    private static final DiscountPolicy DEFAULT_POLICY = new DiscountPolicy(new DiscountSettings(
            LocalDate.of(2026, 1, 1), LocalDate.of(2027, 12, 31), ZoneId.of("America/Bogota"),
            new Percentage(10), new Percentage(50), new Percentage(5), 3, 30));

    @Autowired
    private OrderRepository orders;

    @Autowired
    private SalesReportReader reports;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void everyOrderHasTheDiscountsAndAmountsTheDomainWouldGiveIt() {
        var all = orders.findAll(new PageRequest(0, 100)).items();
        assertThat(all).hasSize(17);

        for (var order : all) {
            var earlier = all.stream()
                    .filter(other -> other.customerId().equals(order.customerId()))
                    .filter(other -> other.placedAt().isBefore(order.placedAt()))
                    .filter(other -> !other.placedAt().isBefore(DEFAULT_POLICY.frequentCustomerSince(order.placedAt())))
                    .count();
            var expected = Order.create(order.customerId(), order.origin(), order.lines(),
                    DEFAULT_POLICY.discountsFor(order.placedAt(), order.origin(), earlier), order.placedAt());

            assertThat(order).as("order %s", order.id())
                    .usingRecursiveComparison()
                    .comparingOnlyFields("discounts", "subtotal", "discountPercentage", "discountAmount", "total")
                    .isEqualTo(expected);
        }
    }

    @Test
    void theStockIsWhatWasCreatedMinusWhatWasSold() {
        var mismatches = jdbc.sql("""
                        SELECT p.sku
                        FROM product p
                        JOIN inventory_item i ON i.product_id = p.id
                        JOIN audit_entry a ON a.action = 'PRODUCT_CREATED' AND a.target_id = p.id::text
                        WHERE (a.details ->> 'initialStock')::int
                              <> i.stock + coalesce((SELECT sum(l.quantity) FROM order_line l
                                                     WHERE l.product_id = p.id), 0)
                        """)
                .query(String.class).list();

        assertThat(mismatches).isEmpty();
        assertThat(jdbc.sql("SELECT count(*) FROM product").query(Long.class).single()).isEqualTo(15);
    }

    @Test
    void theReportsHaveSomethingToShow() {
        assertThat(reports.topSellingProducts(5))
                .extracting(product -> product.sku().value(), TopSellingProduct::active)
                .containsExactly(
                        tuple("MOU-WL-01", true),
                        tuple("CAB-USBC-1M", true),
                        tuple("MEM-USB-64", true),
                        tuple("MON-24-FHD", true),
                        tuple("TAB-10", false));
        assertThat(reports.topCustomers(5))
                .extracting(customer -> customer.email().value(), TopCustomer::orders)
                .startsWith(tuple("ana.perez@example.com", 6L));
        assertThat(reports.activeProducts(new PageRequest(0, 50)).totalItems()).isEqualTo(14);
    }

    @Test
    void runningTheScriptAgainChangesNothing() {
        var before = counts();

        jdbc.sql(readSampleScript()).update();

        assertThat(counts()).isEqualTo(before);
    }

    @Test
    void refusesToLoadOverAnotherUserWithASampleEmail() {
        // Sofía keeps her id but frees her email, which a different account then takes.
        jdbc.sql("UPDATE app_user SET email = 'sofia.old@example.com' WHERE email = 'sofia.herrera@example.com'")
                .update();
        jdbc.sql("""
                        INSERT INTO app_user (id, email, full_name, password_hash, role, enabled, created_at, version)
                        VALUES (gen_random_uuid(), 'sofia.herrera@example.com', 'Other', '{bcrypt}x', 'CUSTOMER',
                                TRUE, now(), 0)
                        """)
                .update();

        assertThatThrownBy(() -> jdbc.sql(readSampleScript()).update())
                .hasMessageContaining("The sample data uses emails or SKUs that already exist");
    }

    private List<Long> counts() {
        return List.of("app_user", "product", "inventory_item", "customer_order", "order_line", "order_discount",
                "audit_entry").stream()
                .map(table -> jdbc.sql("SELECT count(*) FROM " + table).query(Long.class).single())
                .toList();
    }

    private static String readSampleScript() {
        try (var script = SampleDataTest.class.getResourceAsStream("/db/sample/R__sample_data.sql")) {
            if (script == null) {
                throw new IllegalStateException("db/sample/R__sample_data.sql is not on the classpath");
            }
            return new String(script.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
