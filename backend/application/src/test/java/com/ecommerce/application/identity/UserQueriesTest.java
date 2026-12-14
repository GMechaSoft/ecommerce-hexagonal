package com.ecommerce.application.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.application.support.InMemoryUserRepository;
import com.ecommerce.domain.identity.Role;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.shared.PageRequest;
import org.junit.jupiter.api.Test;

class UserQueriesTest {

    private final InMemoryUserRepository users = new InMemoryUserRepository();

    @Test
    void getsAUserWithoutItsPasswordHash() {
        var ana = users.add(Fixtures.user("ana@example.com", Role.CUSTOMER));

        var result = new GetUserHandler(users).handle(new GetUserQuery(ana.id()));

        assertThat(result.id()).isEqualTo(ana.id());
        assertThat(result.toString()).doesNotContain("hashed:");
    }

    @Test
    void failsForAnUnknownUser() {
        assertThatThrownBy(() -> new GetUserHandler(users).handle(new GetUserQuery(UserId.newId())))
                .isInstanceOf(UserNotFoundException.class);
    }

    @Test
    void listsUsersPageByPageOrderedByEmail() {
        users.add(Fixtures.user("carla@example.com", Role.CUSTOMER));
        users.add(Fixtures.user("ana@example.com", Role.CUSTOMER));
        users.add(Fixtures.user("bruno@example.com", Role.ADMIN));

        var page = new ListUsersHandler(users).handle(new ListUsersQuery(new PageRequest(0, 2)));

        assertThat(page.items()).extracting(UserResult::email).containsExactly("ana@example.com", "bruno@example.com");
        assertThat(page.totalItems()).isEqualTo(3);
        assertThat(page.totalPages()).isEqualTo(2);
    }
}
