package com.ecommerce.http.shared;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * {@code app.cors.allowed-origins}: empty by default, because the frontend reaches the API
 * through a proxy on its own origin (ADR 0008). Set it only when they are served apart.
 */
@ConfigurationProperties("app.cors")
record CorsProperties(@DefaultValue List<String> allowedOrigins) {
}
