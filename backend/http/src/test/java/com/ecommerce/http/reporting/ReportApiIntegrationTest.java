package com.ecommerce.http.reporting;

import static com.ecommerce.http.support.ApiTestSupport.adminToken;
import static com.ecommerce.http.support.ApiTestSupport.bearer;
import static com.ecommerce.http.support.ApiTestSupport.body;
import static com.ecommerce.http.support.ApiTestSupport.customerToken;
import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.http.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * The reports through the API. The database is shared with the other API tests, so the
 * assertions look for this test's own rows instead of the exact contents of each report.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ReportApiIntegrationTest {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void theReportsShowWhatWasSold() {
        var admin = adminToken(mvc);
        var product = createProduct(admin, 10);
        var customer = customerToken(mvc);
        assertThat(placeOrder(customer, product, 4)).hasStatus(HttpStatus.CREATED);

        var active = report(admin, "/active-products?size=100");
        assertThat(active).hasStatusOk();
        assertThat(JsonPath.<List<Integer>>read(body(active), "$.items[?(@.productId == '%s')].stock"
                .formatted(product))).containsExactly(6);

        var topProducts = report(admin, "/top-selling-products");
        assertThat(topProducts).hasStatusOk();
        assertThat(JsonPath.<List<Object>>read(body(topProducts), "$")).hasSizeBetween(1, 5);
        assertThat(JsonPath.<Integer>read(body(topProducts), "$[0].rank")).isEqualTo(1);

        var topCustomers = report(admin, "/top-customers");
        assertThat(topCustomers).hasStatusOk();
        assertThat(JsonPath.<List<Object>>read(body(topCustomers), "$")).hasSizeBetween(1, 5);
    }

    @Test
    void onlyAdministratorsSeeTheReports() {
        assertThat(mvc.get().uri("/api/reports/top-customers")).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(report(customerToken(mvc), "/top-customers")).hasStatus(HttpStatus.FORBIDDEN);
    }

    private MvcTestResult report(String token, String path) {
        return mvc.get().uri("/api/reports" + path).header(HttpHeaders.AUTHORIZATION, bearer(token)).exchange();
    }

    private String createProduct(String token, int initialStock) {
        var sku = "R-" + UUID.randomUUID().toString().substring(0, 13).toUpperCase();
        var created = mvc.post().uri("/api/products")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"sku": "%s", "name": "Item", "category": "Report tests", "price": 10, "initialStock": %d}
                        """.formatted(sku, initialStock))
                .exchange();
        assertThat(created).hasStatus(HttpStatus.CREATED);
        return JsonPath.read(body(created), "$.id");
    }

    private MvcTestResult placeOrder(String token, String productId, int quantity) {
        return mvc.post().uri("/api/orders")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"lines": [{"productId": "%s", "quantity": %d}]}
                        """.formatted(productId, quantity))
                .exchange();
    }
}
