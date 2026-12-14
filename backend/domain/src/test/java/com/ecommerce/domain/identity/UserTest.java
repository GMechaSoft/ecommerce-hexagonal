package com.ecommerce.domain.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.domain.shared.DomainValidationException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class UserTest {

    private static final Instant NOW = Instant.parse("2026-12-13T10:00:00Z");
    private static final Email EMAIL = new Email("ana@example.com");
    private static final PasswordHash HASH = new PasswordHash("{bcrypt}hash");

    @Test
    void createsAnEnabledUserWithAGeneratedId() {
        var user = User.create(EMAIL, "  Ana Gómez ", HASH, Role.CUSTOMER, NOW);

        assertThat(user.id()).isNotNull();
        assertThat(user.email()).isEqualTo(EMAIL);
        assertThat(user.fullName()).isEqualTo("Ana Gómez");
        assertThat(user.passwordHash()).isEqualTo(HASH);
        assertThat(user.role()).isEqualTo(Role.CUSTOMER);
        assertThat(user.isEnabled()).isTrue();
        assertThat(user.createdAt()).isEqualTo(NOW);
    }

    @Test
    void givesEveryNewUserADifferentId() {
        var first = User.create(EMAIL, "Ana", HASH, Role.CUSTOMER, NOW);
        var second = User.create(EMAIL, "Ana", HASH, Role.CUSTOMER, NOW);

        assertThat(first.id()).isNotEqualTo(second.id());
    }

    @Test
    void rejectsABlankFullName() {
        assertThatThrownBy(() -> User.create(EMAIL, "   ", HASH, Role.CUSTOMER, NOW))
                .isInstanceOf(DomainValidationException.class)
                .hasMessageContaining("fullName");
    }

    @Test
    void rejectsAFullNameLongerThanTheColumn() {
        var name = "a".repeat(User.MAX_FULL_NAME_LENGTH + 1);

        assertThatThrownBy(() -> User.create(EMAIL, name, HASH, Role.CUSTOMER, NOW))
                .isInstanceOf(DomainValidationException.class);
    }

    @Test
    void disablesAndEnablesAgain() {
        var user = User.create(EMAIL, "Ana", HASH, Role.CUSTOMER, NOW);

        user.disable();
        assertThat(user.isEnabled()).isFalse();

        user.enable();
        assertThat(user.isEnabled()).isTrue();
    }

    @Test
    void reconstituteKeepsTheStoredValuesAsTheyAre() {
        var id = UserId.newId();

        var user = User.reconstitute(id, EMAIL, "Ana", HASH, Role.ADMIN, false, NOW);

        assertThat(user.id()).isEqualTo(id);
        assertThat(user.role()).isEqualTo(Role.ADMIN);
        assertThat(user.isEnabled()).isFalse();
    }
}
