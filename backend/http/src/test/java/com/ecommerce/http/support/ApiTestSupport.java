package com.ecommerce.http.support;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import java.io.UnsupportedEncodingException;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Sign-up and login shortcuts for API tests that share one application context. */
public final class ApiTestSupport {

    /** Created at startup from the test properties. */
    public static final String ADMIN_EMAIL = "admin@ecommerce.test";
    public static final String ADMIN_PASSWORD = "admin-test-password";
    public static final String PASSWORD = "secret-pass-123";

    private ApiTestSupport() {
    }

    public static String adminToken(MockMvcTester mvc) {
        return login(mvc, ADMIN_EMAIL, ADMIN_PASSWORD);
    }

    /** Registers a new customer with a unique email and returns their token. */
    public static String customerToken(MockMvcTester mvc) {
        var email = uniqueEmail();
        assertThat(register(mvc, email)).hasStatus2xxSuccessful();
        return login(mvc, email, PASSWORD);
    }

    public static MvcTestResult register(MockMvcTester mvc, String email) {
        return mvc.post().uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "fullName": "Customer", "password": "%s"}
                        """.formatted(email, PASSWORD))
                .exchange();
    }

    public static MvcTestResult loginRequest(MockMvcTester mvc, String email, String password) {
        return mvc.post().uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "password": "%s"}
                        """.formatted(email, password))
                .exchange();
    }

    public static String login(MockMvcTester mvc, String email, String password) {
        var result = loginRequest(mvc, email, password);
        assertThat(result).hasStatusOk();
        return JsonPath.read(body(result), "$.accessToken");
    }

    public static String bearer(String token) {
        return "Bearer " + token;
    }

    public static String body(MvcTestResult result) {
        try {
            return result.getResponse().getContentAsString();
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    public static String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@example.com";
    }
}
