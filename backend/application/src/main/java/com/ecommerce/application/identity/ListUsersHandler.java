package com.ecommerce.application.identity;

import com.ecommerce.domain.identity.UserRepository;
import com.ecommerce.domain.shared.Page;
import org.springframework.transaction.annotation.Transactional;

public class ListUsersHandler {

    private final UserRepository users;

    public ListUsersHandler(UserRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    public Page<UserResult> handle(ListUsersQuery query) {
        return users.findAll(query.pageRequest()).map(UserResult::from);
    }
}
