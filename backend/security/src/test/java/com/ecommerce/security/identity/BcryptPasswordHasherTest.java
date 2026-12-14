package com.ecommerce.security.identity;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class BcryptPasswordHasherTest {

    private final BcryptPasswordHasher hasher = new BcryptPasswordHasher();

    @Test
    void hashesWithTheAlgorithmPrefixAndASalt() {
        var first = hasher.hash("correct-horse");
        var second = hasher.hash("correct-horse");

        assertThat(first.value()).startsWith("{bcrypt}$2a$").hasSize(68);
        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void matchesOnlyTheOriginalPassword() {
        var hash = hasher.hash("correct-horse");

        assertThat(hasher.matches("correct-horse", hash)).isTrue();
        assertThat(hasher.matches("Correct-horse", hash)).isFalse();
    }

    @Test
    void doesNotMatchAPasswordOverTheBcryptLimitInsteadOfFailing() {
        var hash = hasher.hash("correct-horse");

        assertThat(hasher.matches("x".repeat(73), hash)).isFalse();
    }
}
