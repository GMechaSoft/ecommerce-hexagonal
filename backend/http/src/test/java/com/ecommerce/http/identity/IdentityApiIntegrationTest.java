package com.ecommerce.http.identity;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.http.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import java.io.UnsupportedEncodingException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * The identity API end to end: security chain, controllers, handlers, adapters and PostgreSQL.
 * The context is shared and not rolled back, so every test uses its own email addresses.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class IdentityApiIntegrationTest {

    /** Created at startup from the test properties. */
    private static final String ADMIN_EMAIL = "admin@ecommerce.test";
    private static final String ADMIN_PASSWORD = "admin-test-password";
    private static final String PASSWORD = "secret-pass-123";

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void healthIsPublic() {
        assertThat(mvc.get().uri("/actuator/health")).hasStatusOk();
    }

    @Test
    void aCustomerRegistersLogsInAndReadsTheirOwnAccount() {
        var email = uniqueEmail();

        var registered = register(email);
        assertThat(registered).hasStatus(HttpStatus.CREATED);
        assertThat(registered).bodyJson().extractingPath("$.role").isEqualTo("CUSTOMER");
        assertThat(registered).bodyJson().doesNotHavePath("$.passwordHash");

        var token = login(email, PASSWORD);
        var me = mvc.get().uri("/api/users/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token);

        assertThat(me).hasStatusOk().bodyJson().extractingPath("$.email").isEqualTo(email);
    }

    @Test
    void anonymousCallsGetA401ProblemWithTheBearerChallenge() {
        var result = mvc.get().uri("/api/users/me").exchange();

        assertThat(result).hasStatus(HttpStatus.UNAUTHORIZED)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
                .hasHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
    }

    @Test
    void aForgedTokenIsRejected() {
        var result = mvc.get().uri("/api/users/me").header(HttpHeaders.AUTHORIZATION, "Bearer not.a.token");

        assertThat(result).hasStatus(HttpStatus.UNAUTHORIZED).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
    }

    @Test
    void aCustomerCannotManageUsers() {
        var email = uniqueEmail();
        register(email);
        var token = login(email, PASSWORD);

        var result = mvc.get().uri("/api/users").header(HttpHeaders.AUTHORIZATION, "Bearer " + token);

        assertThat(result).hasStatus(HttpStatus.FORBIDDEN).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
    }

    @Test
    void anAdministratorCreatesListsAndDisablesUsers() {
        var admin = login(ADMIN_EMAIL, ADMIN_PASSWORD);
        var email = uniqueEmail();

        var created = mvc.post().uri("/api/users")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "fullName": "Staff", "password": "%s", "role": "ADMIN"}
                        """.formatted(email, PASSWORD))
                .exchange();
        assertThat(created).hasStatus(HttpStatus.CREATED).bodyJson().extractingPath("$.role").isEqualTo("ADMIN");
        String id = JsonPath.read(body(created), "$.id");
        assertThat(created).hasHeader(HttpHeaders.LOCATION, "/api/users/" + id);

        var list = mvc.get().uri("/api/users?page=0&size=100").header(HttpHeaders.AUTHORIZATION, "Bearer " + admin);
        assertThat(list).hasStatusOk().bodyJson().extractingPath("$.totalItems").asNumber().isNotNull();

        var disabled = mvc.patch().uri("/api/users/" + id)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"enabled\": false}");
        assertThat(disabled).hasStatusOk().bodyJson().extractingPath("$.enabled").isEqualTo(false);

        assertThat(loginRequest(email, PASSWORD)).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void anAdministratorCannotDisableThemself() {
        var admin = login(ADMIN_EMAIL, ADMIN_PASSWORD);
        String id = JsonPath.read(body(mvc.get().uri("/api/users/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin).exchange()), "$.id");

        var result = mvc.patch().uri("/api/users/" + id)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"enabled\": false}");

        assertThat(result).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
    }

    @Test
    void anUnknownUserIsA404() {
        var admin = login(ADMIN_EMAIL, ADMIN_PASSWORD);

        var result = mvc.get().uri("/api/users/" + UUID.randomUUID())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + admin);

        assertThat(result).hasStatus(HttpStatus.NOT_FOUND).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
    }

    @Test
    void registeringTheSameEmailTwiceIsA409() {
        var email = uniqueEmail();
        register(email);

        assertThat(register(email.toUpperCase())).hasStatus(HttpStatus.CONFLICT);
    }

    @Test
    void invalidFieldsAreA400ThatNamesEachField() {
        var result = mvc.post().uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"not-an-email\", \"fullName\": \"\", \"password\": \"short\"}");

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST).bodyJson()
                .extractingPath("$.errors").asMap().containsOnlyKeys("email", "fullName", "password");
    }

    @Test
    void aFailedLoginIsA401AndStaysInTheAuditLog() {
        var email = uniqueEmail();

        assertThat(loginRequest(email, "wrong-password")).hasStatus(HttpStatus.UNAUTHORIZED)
                .bodyJson().extractingPath("$.detail").isEqualTo("Invalid email or password");

        // Recorded in its own transaction, so the rollback of the login did not erase it.
        var failures = jdbc.sql("SELECT count(*) FROM audit_entry WHERE action = 'LOGIN_FAILED'"
                        + " AND details ->> 'email' = :email")
                .param("email", email)
                .query(Long.class)
                .single();
        assertThat(failures).isEqualTo(1L);
    }

    private MvcTestResult register(String email) {
        return mvc.post().uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "fullName": "Customer", "password": "%s"}
                        """.formatted(email, PASSWORD))
                .exchange();
    }

    private MvcTestResult loginRequest(String email, String password) {
        return mvc.post().uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "password": "%s"}
                        """.formatted(email, password))
                .exchange();
    }

    private String login(String email, String password) {
        var result = loginRequest(email, password);
        assertThat(result).hasStatusOk();
        return JsonPath.read(body(result), "$.accessToken");
    }

    private static String body(MvcTestResult result) {
        try {
            return result.getResponse().getContentAsString();
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@example.com";
    }
}
