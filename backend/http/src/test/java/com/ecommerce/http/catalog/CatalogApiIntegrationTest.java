package com.ecommerce.http.catalog;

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
 * The catalog API end to end. The context and the database are shared with other tests, so
 * each test creates its own products under a unique category and searches only that category.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CatalogApiIntegrationTest {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void anAdministratorCreatesAProductThatAnybodyCanFind() {
        var category = uniqueCategory();
        var sku = uniqueSku();

        var created = create(adminToken(mvc), sku, "Laptop 13", category, "999.9");

        assertThat(created).hasStatus(HttpStatus.CREATED).bodyJson().extractingPath("$.price").isEqualTo(999.90);
        String id = JsonPath.read(body(created), "$.id");
        assertThat(created).hasHeader(HttpHeaders.LOCATION, "/api/products/" + id);

        assertThat(mvc.get().uri("/api/products/" + id)).hasStatusOk()
                .bodyJson().extractingPath("$.sku").isEqualTo(sku.toUpperCase());
        assertThat(skus(mvc.get().uri("/api/products?category=" + category).exchange())).containsExactly(sku);
    }

    @Test
    void searchesBySeveralCriteriaWithoutLogin() {
        var admin = adminToken(mvc);
        var category = uniqueCategory();
        var cheap = uniqueSku();
        var pricey = uniqueSku();
        create(admin, cheap, "Wireless mouse", category, "25.50");
        create(admin, pricey, "Gaming mouse", category, "80");
        create(admin, uniqueSku(), "Keyboard", category, "60");

        var result = mvc.get().uri("/api/products?q=MOUSE&category={c}&minPrice=20&maxPrice=100&sort=PRICE_DESC",
                category).exchange();

        assertThat(result).hasStatusOk();
        assertThat(skus(result)).containsExactly(pricey, cheap);
    }

    @Test
    void aDeletedProductIsHiddenFromCustomersButNotFromAdministrators() {
        var admin = adminToken(mvc);
        var category = uniqueCategory();
        String id = JsonPath.read(body(create(admin, uniqueSku(), "Old laptop", category, "100")), "$.id");

        assertThat(mvc.delete().uri("/api/products/" + id).header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .hasStatus(HttpStatus.NO_CONTENT);

        assertThat(mvc.get().uri("/api/products/" + id)).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(skus(mvc.get().uri("/api/products?category={c}&status=INACTIVE", category).exchange())).isEmpty();
        assertThat(mvc.get().uri("/api/products/" + id).header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .hasStatusOk().bodyJson().extractingPath("$.active").isEqualTo(false);
        assertThat(skus(mvc.get().uri("/api/products?category={c}&status=INACTIVE", category)
                .header(HttpHeaders.AUTHORIZATION, bearer(admin)).exchange())).hasSize(1);

        var reactivated = mvc.patch().uri("/api/products/" + id)
                .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"active\": true}");
        assertThat(reactivated).hasStatusOk().bodyJson().extractingPath("$.active").isEqualTo(true);
    }

    @Test
    void anAdministratorUpdatesAProductButNotItsSku() {
        var admin = adminToken(mvc);
        var sku = uniqueSku();
        String id = JsonPath.read(body(create(admin, sku, "Laptop", uniqueCategory(), "100")), "$.id");

        var updated = mvc.put().uri("/api/products/" + id)
                .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "Laptop Pro", "description": "Faster", "category": "Computers", "price": 120}
                        """);

        assertThat(updated).hasStatusOk().bodyJson().extractingPath("$.name").isEqualTo("Laptop Pro");
        assertThat(updated).bodyJson().extractingPath("$.sku").isEqualTo(sku.toUpperCase());
    }

    @Test
    void onlyAdministratorsChangeTheCatalog() {
        var request = """
                {"sku": "%s", "name": "Laptop", "category": "Computers", "price": 10, "initialStock": 0}
                """.formatted(uniqueSku());

        assertThat(mvc.post().uri("/api/products").contentType(MediaType.APPLICATION_JSON).content(request))
                .hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(mvc.post().uri("/api/products").contentType(MediaType.APPLICATION_JSON).content(request)
                .header(HttpHeaders.AUTHORIZATION, bearer(customerToken(mvc))))
                .hasStatus(HttpStatus.FORBIDDEN);
    }

    @Test
    void rejectsADuplicateSkuAndInvalidData() {
        var admin = adminToken(mvc);
        var sku = uniqueSku();
        create(admin, sku, "Laptop", uniqueCategory(), "10");

        assertThat(create(admin, sku.toLowerCase(), "Other", uniqueCategory(), "10")).hasStatus(HttpStatus.CONFLICT);
        assertThat(create(admin, uniqueSku(), "Laptop", uniqueCategory(), "0")).hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().extractingPath("$.errors.price").isNotNull();
        assertThat(create(admin, uniqueSku(), "Laptop", uniqueCategory(), "10.999")).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(mvc.get().uri("/api/products?minPrice=10&maxPrice=5")).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(mvc.get().uri("/api/products?sort=RANDOM")).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void anUnknownProductIsA404() {
        assertThat(mvc.get().uri("/api/products/" + UUID.randomUUID())).hasStatus(HttpStatus.NOT_FOUND)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
    }

    private MvcTestResult create(String token, String sku, String name, String category, String price) {
        return mvc.post().uri("/api/products")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"sku": "%s", "name": "%s", "category": "%s", "price": %s, "initialStock": 3}
                        """.formatted(sku, name, category, price))
                .exchange();
    }

    private static List<String> skus(MvcTestResult result) {
        List<String> skus = JsonPath.read(body(result), "$.items[*].sku");
        return skus;
    }

    private static String uniqueSku() {
        return "T-" + UUID.randomUUID().toString().substring(0, 13).toUpperCase();
    }

    private static String uniqueCategory() {
        return "Category " + UUID.randomUUID();
    }
}
