package com.ecommerce.security.identity;

import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

/** Builds the HS256 key shared by the token issuer and the decoder. */
public final class JwtKeys {

    /** HS256 needs a key at least as long as its 256-bit output (RFC 7518, section 3.2). */
    public static final int MIN_SECRET_BYTES = 32;

    private JwtKeys() {
    }

    public static SecretKey hmacSha256(String secret) {
        var bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalArgumentException(
                    "The JWT secret must be at least " + MIN_SECRET_BYTES + " bytes long");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }
}
