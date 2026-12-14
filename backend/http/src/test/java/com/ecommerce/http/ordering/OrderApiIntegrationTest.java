package com.ecommerce.http.ordering;

import static com.ecommerce.http.support.ApiTestSupport.adminToken;
import static com.ecommerce.http.support.ApiTestSupport.bearer;
import static com.ecommerce.http.support.ApiTestSupport.body;
import static com.ecommerce.http.support.ApiTestSupport.customerToken;
import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.http.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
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
 * The ordering API end to end. The test properties put every day inside the promotion, so each
 * order gets at least 10 %. Each test creates its own products and customers.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class OrderApiIntegrationTest {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void aCustomerPlacesAnOrderAndTheStockGoesDown() {
        var admin = adminToken(mvc);
        var laptop = createProduct(admin, "1000.00", 5);
        var mouse = createProduct(admin, "20.50", 5);
        var customer = customerToken(mvc);

        var placed = place(customer, line(laptop, 1) + "," + line(mouse, 2));

        assertThat(placed).hasStatus(HttpStatus.CREATED).hasHeader(HttpHeaders.LOCATION,
                "/api/orders/" + JsonPath.read(body(placed), "$.id"));
        assertThat(placed).bodyJson().extractingPath("$.origin").isEqualTo("MANUAL");
        assertThat(placed).bodyJson().extractingPath("$.subtotal").isEqualTo(1041.00);
        assertThat(placed).bodyJson().extractingPath("$.discounts[0].rule").isEqualTo("PROMOTION_PERIOD");
        assertThat(placed).bodyJson().extractingPath("$.discountAmount").isEqualTo(104.10);
        assertThat(placed).bodyJson().extractingPath("$.total").isEqualTo(936.90);
        assertThat(placed).bodyJson().extractingPath("$.lines[0].name").isEqualTo("Item");
        assertThat(placed).bodyJson().extractingPath("$.lines[0].sku").asString().startsWith("O-");
        assertThat(placed).bodyJson().extractingPath("$.customer.fullName").isEqualTo("Customer");
        assertThat(placed).bodyJson().extractingPath("$.customer.email").asString().endsWith("@example.com");
        assertThat(stockOf(admin, laptop)).isEqualTo(4);
        assertThat(stockOf(admin, mouse)).isEqualTo(3);
    }

    @Test
    void aLineWithoutStockRollsBackTheWholeOrder() {
        var admin = adminToken(mvc);
        var plenty = createProduct(admin, "10.00", 5);
        var scarce = createProduct(admin, "10.00", 1);
        var customer = customerToken(mvc);

        assertThat(place(customer, line(plenty, 2) + "," + line(scarce, 2)))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(stockOf(admin, plenty)).isEqualTo(5);
        assertThat(stockOf(admin, scarce)).isEqualTo(1);
        assertThat(mvc.get().uri("/api/orders").header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .bodyJson().extractingPath("$.totalItems").isEqualTo(0);
    }

    @Test
    void aRandomOrderGetsTheRandomOrderDiscount() {
        var admin = adminToken(mvc);
        createProduct(admin, "10.00", 5);
        var customer = customerToken(mvc);

        var placed = mvc.post().uri("/api/orders/random").header(HttpHeaders.AUTHORIZATION, bearer(customer)).exchange();

        assertThat(placed).hasStatus(HttpStatus.CREATED);
        assertThat(placed).bodyJson().extractingPath("$.origin").isEqualTo("RANDOM");
        assertThat(placed).bodyJson().extractingPath("$.discountPercentage").isEqualTo(60);
    }

    @Test
    void customersSeeOnlyTheirOrdersAndAdministratorsSeeThemAll() {
        var admin = adminToken(mvc);
        var product = createProduct(admin, "10.00", 5);
        var ana = customerToken(mvc);
        var bob = customerToken(mvc);
        String id = JsonPath.read(body(place(ana, line(product, 1))), "$.id");

        assertThat(get(ana, id)).hasStatusOk();
        assertThat(get(bob, id)).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(get(admin, id)).hasStatusOk();
        assertThat(mvc.get().uri("/api/orders").header(HttpHeaders.AUTHORIZATION, bearer(ana)))
                .bodyJson().extractingPath("$.items[0].id").isEqualTo(id);
        assertThat(mvc.get().uri("/api/orders").header(HttpHeaders.AUTHORIZATION, bearer(bob)))
                .bodyJson().extractingPath("$.totalItems").isEqualTo(0);
    }

    @Test
    void onlyCustomersPlaceOrders() {
        var admin = adminToken(mvc);
        var product = createProduct(admin, "10.00", 5);

        assertThat(place(admin, line(product, 1))).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(mvc.post().uri("/api/orders/random")).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(mvc.get().uri("/api/orders")).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void rejectsInvalidOrders() {
        var admin = adminToken(mvc);
        var product = createProduct(admin, "10.00", 5);
        var customer = customerToken(mvc);

        assertThat(place(customer, "")).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(place(customer, line(product, 0))).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(place(customer, line(product, 1001))).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(place(customer, line(product, 1) + "," + line(product, 1))).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(place(customer, line(UUID.randomUUID().toString(), 1))).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(mvc.delete().uri("/api/orders/" + UUID.randomUUID())
                .header(HttpHeaders.AUTHORIZATION, bearer(customer))).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(stockOf(admin, product)).isEqualTo(5);
    }

    @Test
    void anInactiveProductCannotBeOrdered() {
        var admin = adminToken(mvc);
        var product = createProduct(admin, "10.00", 5);
        assertThat(mvc.delete().uri("/api/products/" + product).header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .hasStatus(HttpStatus.NO_CONTENT);

        assertThat(place(customerToken(mvc), line(product, 1))).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
    }

    @Test
    void concurrentOrdersForTheLastUnitSucceedOnlyOnce() throws Exception {
        var admin = adminToken(mvc);
        var product = createProduct(admin, "10.00", 1);
        var customers = new ArrayList<String>();
        for (var i = 0; i < 6; i++) {
            customers.add(customerToken(mvc));
        }
        var start = new CountDownLatch(1);

        var statuses = new ArrayList<Integer>();
        try (var executor = Executors.newFixedThreadPool(customers.size())) {
            var requests = new ArrayList<Future<Integer>>();
            for (var customer : customers) {
                Callable<Integer> order = () -> {
                    start.await();
                    return place(customer, line(product, 1)).getResponse().getStatus();
                };
                requests.add(executor.submit(order));
            }
            start.countDown();
            for (var request : requests) {
                statuses.add(request.get(30, TimeUnit.SECONDS));
            }
        }

        assertThat(statuses).containsOnlyOnce(201).filteredOn(status -> status == 422).hasSize(5);
        assertThat(stockOf(admin, product)).isZero();
    }

    private String createProduct(String token, String price, int initialStock) {
        var sku = "O-" + UUID.randomUUID().toString().substring(0, 13).toUpperCase();
        var created = mvc.post().uri("/api/products")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"sku": "%s", "name": "Item", "category": "Order tests", "price": %s, "initialStock": %d}
                        """.formatted(sku, price, initialStock))
                .exchange();
        assertThat(created).hasStatus(HttpStatus.CREATED);
        return JsonPath.read(body(created), "$.id");
    }

    private int stockOf(String token, String productId) {
        var result = mvc.get().uri("/api/inventory/" + productId).header(HttpHeaders.AUTHORIZATION, bearer(token))
                .exchange();
        assertThat(result).hasStatusOk();
        return JsonPath.read(body(result), "$.stock");
    }

    private MvcTestResult place(String token, String lines) {
        return mvc.post().uri("/api/orders")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"lines\": [" + lines + "]}")
                .exchange();
    }

    private MvcTestResult get(String token, String id) {
        return mvc.get().uri("/api/orders/" + id).header(HttpHeaders.AUTHORIZATION, bearer(token)).exchange();
    }

    private static String line(String productId, int quantity) {
        return "{\"productId\": \"%s\", \"quantity\": %d}".formatted(productId, quantity);
    }
}
