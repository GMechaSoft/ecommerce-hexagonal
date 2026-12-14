package com.ecommerce.security.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.domain.identity.Email;
import com.ecommerce.domain.identity.PasswordHash;
import com.ecommerce.domain.identity.Role;
import com.ecommerce.domain.identity.User;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidationException;

class JwtTokenIssuerTest {

    private static final String SECRET = "test-secret-that-is-at-least-32-bytes-long";
    private static final String ISSUER = "ecommerce";
    private static final Duration TTL = Duration.ofHours(1);

    private final User admin = User.create(new Email("root@example.com"), "Root", new PasswordHash("{bcrypt}x"),
            Role.ADMIN, Instant.now());

    @Test
    void issuesATokenTheDecoderAccepts() {
        var now = Instant.now();
        var issuer = new JwtTokenIssuer(JwtKeys.hmacSha256(SECRET), ISSUER, TTL, Clock.fixed(now, ZoneOffset.UTC));

        var token = issuer.issue(admin);
        var jwt = JwtDecoderFactory.hmacSha256(JwtKeys.hmacSha256(SECRET), ISSUER).decode(token.value());

        assertThat(jwt.getSubject()).isEqualTo(admin.id().toString());
        assertThat(jwt.getClaimAsStringList(JwtTokenIssuer.ROLES_CLAIM)).containsExactly("ADMIN");
        assertThat(jwt.getHeaders()).containsEntry("alg", "HS256");
        assertThat(token.expiresAt()).isEqualTo(now.plus(TTL));
        assertThat(jwt.getClaims()).doesNotContainKeys("email", "name");
    }

    @Test
    void rejectsAnExpiredToken() {
        var twoHoursAgo = Clock.fixed(Instant.now().minus(Duration.ofHours(2)), ZoneOffset.UTC);
        var token = new JwtTokenIssuer(JwtKeys.hmacSha256(SECRET), ISSUER, TTL, twoHoursAgo).issue(admin);

        var decoder = JwtDecoderFactory.hmacSha256(JwtKeys.hmacSha256(SECRET), ISSUER);

        assertThatThrownBy(() -> decoder.decode(token.value())).isInstanceOf(JwtValidationException.class);
    }

    @Test
    void rejectsATokenSignedWithAnotherKey() {
        var token = new JwtTokenIssuer(JwtKeys.hmacSha256("another-secret-also-at-least-32-bytes"), ISSUER, TTL,
                Clock.systemUTC()).issue(admin);

        var decoder = JwtDecoderFactory.hmacSha256(JwtKeys.hmacSha256(SECRET), ISSUER);

        assertThatThrownBy(() -> decoder.decode(token.value())).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsATokenFromAnotherIssuer() {
        var token = new JwtTokenIssuer(JwtKeys.hmacSha256(SECRET), "someone-else", TTL, Clock.systemUTC()).issue(admin);

        var decoder = JwtDecoderFactory.hmacSha256(JwtKeys.hmacSha256(SECRET), ISSUER);

        assertThatThrownBy(() -> decoder.decode(token.value())).isInstanceOf(JwtValidationException.class);
    }

    @Test
    void refusesASecretShorterThan32Bytes() {
        assertThatThrownBy(() -> JwtKeys.hmacSha256("too-short"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("32 bytes");
    }
}
