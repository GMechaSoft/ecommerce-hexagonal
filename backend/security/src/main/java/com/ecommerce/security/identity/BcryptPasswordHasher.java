package com.ecommerce.security.identity;

import com.ecommerce.application.identity.PasswordHasher;
import com.ecommerce.domain.identity.PasswordHash;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * BCrypt through a {@link DelegatingPasswordEncoder}: hashes carry their algorithm as a prefix
 * ({@code {bcrypt}...}), so a stronger algorithm can be added later and old hashes still match.
 */
public class BcryptPasswordHasher implements PasswordHasher {

    private static final String BCRYPT = "bcrypt";
    private static final int MAX_PASSWORD_BYTES = 72;

    private final PasswordEncoder encoder;

    public BcryptPasswordHasher() {
        this.encoder = new DelegatingPasswordEncoder(BCRYPT, Map.of(BCRYPT, new BCryptPasswordEncoder()));
    }

    @Override
    public PasswordHash hash(String rawPassword) {
        var encoded = encoder.encode(rawPassword);
        if (encoded == null) {
            throw new IllegalStateException("The password encoder returned no hash");
        }
        return new PasswordHash(encoded);
    }

    /**
     * A password over BCrypt's 72-byte limit can never have been stored (see the password
     * policy), so it does not match; the encoder would otherwise reject it with an exception.
     */
    @Override
    public boolean matches(String rawPassword, PasswordHash hash) {
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            return false;
        }
        return encoder.matches(rawPassword, hash.value());
    }
}
