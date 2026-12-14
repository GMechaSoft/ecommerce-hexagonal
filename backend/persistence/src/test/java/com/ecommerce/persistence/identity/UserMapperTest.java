package com.ecommerce.persistence.identity;

import static org.assertj.core.api.Assertions.assertThat;

import com.ecommerce.domain.identity.Email;
import com.ecommerce.domain.identity.PasswordHash;
import com.ecommerce.domain.identity.Role;
import com.ecommerce.domain.identity.User;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class UserMapperTest {

    @Test
    void roundTripKeepsEveryField() {
        var user = User.create(new Email("ana@example.com"), "Ana", new PasswordHash("{bcrypt}x"), Role.ADMIN,
                Instant.parse("2026-12-13T10:00:00Z"));
        user.disable();

        var back = UserMapper.toDomain(UserMapper.toEntity(user));

        assertThat(back).usingRecursiveComparison().isEqualTo(user);
    }

    @Test
    void copyIntoKeepsTheVersionOfTheManagedRow() {
        var user = User.create(new Email("ana@example.com"), "Ana", new PasswordHash("{bcrypt}x"), Role.CUSTOMER,
                Instant.parse("2026-12-13T10:00:00Z"));
        var managed = UserMapper.toEntity(user);
        managed.version = 7;
        user.disable();

        UserMapper.copyInto(user, managed);

        assertThat(managed.enabled).isFalse();
        assertThat(managed.version).isEqualTo(7);
    }
}
