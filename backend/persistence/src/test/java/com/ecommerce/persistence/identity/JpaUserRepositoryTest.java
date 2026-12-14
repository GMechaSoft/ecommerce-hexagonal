package com.ecommerce.persistence.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.domain.identity.Email;
import com.ecommerce.domain.identity.PasswordHash;
import com.ecommerce.domain.identity.Role;
import com.ecommerce.domain.identity.User;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.identity.UserRepository;
import com.ecommerce.domain.shared.PageRequest;
import com.ecommerce.persistence.AdaptersTestConfiguration;
import jakarta.persistence.PersistenceException;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import(AdaptersTestConfiguration.class)
class JpaUserRepositoryTest {

    // PostgreSQL keeps microseconds; a value with nanoseconds would not survive the round trip.
    private static final Instant NOW = Instant.parse("2026-12-13T10:00:00.123456Z");

    @Autowired
    private UserRepository users;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void storesAndReadsBackAUser() {
        var ana = newUser("ana@example.com", Role.CUSTOMER);

        users.save(ana);
        flushAndClear();

        var found = users.findById(ana.id()).orElseThrow();
        assertThat(found).usingRecursiveComparison().isEqualTo(ana);
    }

    @Test
    void findsAUserByEmail() {
        var ana = newUser("ana@example.com", Role.CUSTOMER);
        users.save(ana);
        flushAndClear();

        assertThat(users.findByEmail(new Email("ANA@example.com"))).get().extracting(User::id).isEqualTo(ana.id());
        assertThat(users.findByEmail(new Email("nobody@example.com"))).isEmpty();
        assertThat(users.findById(UserId.newId())).isEmpty();
    }

    @Test
    void answersWhetherAnEmailOrARoleExists() {
        users.save(newUser("ana@example.com", Role.CUSTOMER));
        flushAndClear();

        assertThat(users.existsByEmail(new Email("ana@example.com"))).isTrue();
        assertThat(users.existsByEmail(new Email("bob@example.com"))).isFalse();
        assertThat(users.existsByRole(Role.CUSTOMER)).isTrue();
        assertThat(users.existsByRole(Role.ADMIN)).isFalse();
    }

    @Test
    void updatesTheStoredRowAndItsVersion() {
        var ana = newUser("ana@example.com", Role.CUSTOMER);
        users.save(ana);
        flushAndClear();

        var loaded = users.findById(ana.id()).orElseThrow();
        loaded.disable();
        users.save(loaded);
        flushAndClear();

        assertThat(users.findById(ana.id()).orElseThrow().isEnabled()).isFalse();
        assertThat(entityManager.find(UserEntity.class, ana.id().value())).extracting(row -> row.version).isEqualTo(1L);
    }

    @Test
    void readsUsersPageByPageOrderedByEmail() {
        users.save(newUser("carla@example.com", Role.CUSTOMER));
        users.save(newUser("ana@example.com", Role.CUSTOMER));
        users.save(newUser("bruno@example.com", Role.ADMIN));
        flushAndClear();

        var second = users.findAll(new PageRequest(1, 2));

        assertThat(second.items()).extracting(u -> u.email().value()).containsExactly("carla@example.com");
        assertThat(second.totalItems()).isEqualTo(3);
    }

    @Test
    void findsSeveralUsersByIdAndSkipsUnknownIds() {
        var ana = newUser("ana@example.com", Role.CUSTOMER);
        var bruno = newUser("bruno@example.com", Role.CUSTOMER);
        users.save(ana);
        users.save(bruno);
        users.save(newUser("carla@example.com", Role.CUSTOMER));
        flushAndClear();

        var found = users.findAllById(List.of(ana.id(), bruno.id(), UserId.newId()));

        assertThat(found).extracting(u -> u.email().value())
                .containsExactlyInAnyOrder("ana@example.com", "bruno@example.com");
        assertThat(users.findAllById(List.of())).isEmpty();
    }

    @Test
    void theDatabaseRejectsADuplicateEmailEvenWithoutTheHandlerCheck() {
        users.save(newUser("ana@example.com", Role.CUSTOMER));
        users.save(newUser("ana@example.com", Role.ADMIN));

        assertThatThrownBy(entityManager::flush).isInstanceOf(PersistenceException.class);
    }

    private static User newUser(String email, Role role) {
        return User.create(new Email(email), "Name", new PasswordHash("{bcrypt}hash"), role, NOW);
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
