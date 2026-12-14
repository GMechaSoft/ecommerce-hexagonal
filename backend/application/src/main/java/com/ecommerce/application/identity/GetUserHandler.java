package com.ecommerce.application.identity;

import com.ecommerce.domain.identity.UserRepository;
import org.springframework.transaction.annotation.Transactional;

public class GetUserHandler {

    private final UserRepository users;

    public GetUserHandler(UserRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    public UserResult handle(GetUserQuery query) {
        return users.findById(query.userId())
                .map(UserResult::from)
                .orElseThrow(() -> new UserNotFoundException(query.userId()));
    }
}
