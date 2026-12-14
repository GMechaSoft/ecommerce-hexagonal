package com.ecommerce.security.identity;

import com.ecommerce.application.identity.IssuedToken;
import com.ecommerce.application.identity.TokenIssuer;
import com.ecommerce.domain.identity.User;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import javax.crypto.SecretKey;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/**
 * Issues HS256 JWTs. The subject is the user id; {@value #ROLES_CLAIM} carries the role, which
 * the HTTP layer turns into {@code ROLE_*} authorities. No email or name: a token can be read
 * by anyone who holds it.
 */
public class JwtTokenIssuer implements TokenIssuer {

    public static final String ROLES_CLAIM = "roles";

    private final JwtEncoder encoder;
    private final String issuer;
    private final Duration timeToLive;
    private final Clock clock;

    public JwtTokenIssuer(SecretKey key, String issuer, Duration timeToLive, Clock clock) {
        this.encoder = NimbusJwtEncoder.withSecretKey(key).algorithm(MacAlgorithm.HS256).build();
        this.issuer = issuer;
        this.timeToLive = timeToLive;
        this.clock = clock;
    }

    @Override
    public IssuedToken issue(User user) {
        var issuedAt = clock.instant();
        var expiresAt = issuedAt.plus(timeToLive);
        var claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(user.id().toString())
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .claim(ROLES_CLAIM, List.of(user.role().name()))
                .build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        var jwt = encoder.encode(JwtEncoderParameters.from(header, claims));
        return new IssuedToken(jwt.getTokenValue(), expiresAt);
    }
}
