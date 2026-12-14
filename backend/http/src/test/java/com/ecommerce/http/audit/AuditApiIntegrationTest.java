package com.ecommerce.http.audit;

import static com.ecommerce.http.support.ApiTestSupport.adminToken;
import static com.ecommerce.http.support.ApiTestSupport.bearer;
import static com.ecommerce.http.support.ApiTestSupport.body;
import static com.ecommerce.http.support.ApiTestSupport.customerToken;
import static com.ecommerce.http.support.ApiTestSupport.register;
import static com.ecommerce.http.support.ApiTestSupport.uniqueEmail;
import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.http.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** The audit query through the API; each test filters by its own new user. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuditApiIntegrationTest {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void anAdministratorSeesWhatAUserDid() {
        var admin = adminToken(mvc);
        var email = uniqueEmail();
        var registered = register(mvc, email);
        assertThat(registered).hasStatus(HttpStatus.CREATED);
        String userId = JsonPath.read(body(registered), "$.id");

        var result = search(admin, "?actorId=" + userId + "&action=USER_REGISTERED");

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$.totalItems").isEqualTo(1);
        assertThat(result).bodyJson().extractingPath("$.items[0].actorEmail").isEqualTo(email);
        assertThat(result).bodyJson().extractingPath("$.items[0].targetType").isEqualTo("USER");
    }

    @Test
    void filtersByDates() {
        var admin = adminToken(mvc);

        var future = search(admin, "?from=2999-01-01T00:00:00Z");
        assertThat(future).hasStatusOk();
        assertThat(JsonPath.<List<Object>>read(body(future), "$.items")).isEmpty();
        assertThat(search(admin, "?from=2026-12-15T00:00:00Z&to=2026-12-14T00:00:00Z"))
                .hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(search(admin, "?action=NOT_AN_ACTION")).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void onlyAdministratorsReadTheAuditLog() {
        assertThat(mvc.get().uri("/api/audit")).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(search(customerToken(mvc), "")).hasStatus(HttpStatus.FORBIDDEN);
    }

    private MvcTestResult search(String token, String query) {
        return mvc.get().uri("/api/audit" + query).header(HttpHeaders.AUTHORIZATION, bearer(token)).exchange();
    }
}
