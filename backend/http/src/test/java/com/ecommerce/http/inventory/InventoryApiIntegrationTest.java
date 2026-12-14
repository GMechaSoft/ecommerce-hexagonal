package com.ecommerce.http.inventory;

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

/** The inventory API end to end. Each test creates its own product in the shared database. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class InventoryApiIntegrationTest {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void anAdministratorSeesAndAdjustsTheStock() {
        var admin = adminToken(mvc);
        var id = createProduct(admin, 4);

        assertThat(stockOf(admin, id)).hasStatusOk().bodyJson().extractingPath("$.stock").isEqualTo(4);
        assertThat(adjust(admin, id, "INCREASE", "6")).hasStatusOk()
                .bodyJson().extractingPath("$.stock").isEqualTo(10);
        assertThat(adjust(admin, id, "DECREASE", "10")).hasStatusOk()
                .bodyJson().extractingPath("$.stock").isEqualTo(0);
        assertThat(mvc.get().uri("/api/inventory").header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .hasStatusOk().bodyJson().extractingPath("$.totalItems").isNotNull();
    }

    @Test
    void theStockNeverGoesBelowZero() {
        var admin = adminToken(mvc);
        var id = createProduct(admin, 1);

        assertThat(adjust(admin, id, "DECREASE", "2")).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(stockOf(admin, id)).bodyJson().extractingPath("$.stock").isEqualTo(1);
    }

    @Test
    void concurrentRequestsForTheLastUnitSucceedOnlyOnce() throws Exception {
        var admin = adminToken(mvc);
        var id = createProduct(admin, 1);
        var start = new CountDownLatch(1);
        Callable<Integer> takeOne = () -> {
            start.await();
            return adjust(admin, id, "DECREASE", "1").getResponse().getStatus();
        };

        var statuses = new ArrayList<Integer>();
        try (var executor = Executors.newFixedThreadPool(8)) {
            var requests = new ArrayList<Future<Integer>>();
            for (var i = 0; i < 8; i++) {
                requests.add(executor.submit(takeOne));
            }
            start.countDown();
            for (var request : requests) {
                statuses.add(request.get(30, TimeUnit.SECONDS));
            }
        }

        assertThat(statuses).containsOnlyOnce(200).filteredOn(status -> status == 422).hasSize(7);
        assertThat(stockOf(admin, id)).bodyJson().extractingPath("$.stock").isEqualTo(0);
    }

    @Test
    void rejectsInvalidAdjustments() {
        var admin = adminToken(mvc);
        var id = createProduct(admin, 1);

        assertThat(adjust(admin, id, "INCREASE", "0")).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(adjust(admin, id, "INCREASE", "2.5")).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(adjust(admin, id, "SET", "1")).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(adjust(admin, UUID.randomUUID().toString(), "INCREASE", "1")).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void onlyAdministratorsUseTheInventory() {
        assertThat(mvc.get().uri("/api/inventory")).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(mvc.get().uri("/api/inventory").header(HttpHeaders.AUTHORIZATION, bearer(customerToken(mvc))))
                .hasStatus(HttpStatus.FORBIDDEN);
    }

    private String createProduct(String token, int initialStock) {
        var sku = "I-" + UUID.randomUUID().toString().substring(0, 13).toUpperCase();
        var created = mvc.post().uri("/api/products")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"sku": "%s", "name": "Item", "category": "Stock tests", "price": 10, "initialStock": %d}
                        """.formatted(sku, initialStock))
                .exchange();
        assertThat(created).hasStatus(HttpStatus.CREATED);
        return JsonPath.read(body(created), "$.id");
    }

    private MvcTestResult stockOf(String token, String id) {
        return mvc.get().uri("/api/inventory/" + id).header(HttpHeaders.AUTHORIZATION, bearer(token)).exchange();
    }

    private MvcTestResult adjust(String token, String id, String type, String quantity) {
        return mvc.post().uri("/api/inventory/" + id + "/adjustments")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"type": "%s", "quantity": %s}
                        """.formatted(type, quantity))
                .exchange();
    }
}
