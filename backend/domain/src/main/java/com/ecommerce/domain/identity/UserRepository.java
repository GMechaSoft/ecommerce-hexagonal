package com.ecommerce.domain.identity;

import com.ecommerce.domain.shared.Page;
import com.ecommerce.domain.shared.PageRequest;
import java.util.Optional;

/** Stores users. Implemented in {@code persistence}. */
public interface UserRepository {

    Optional<User> findById(UserId id);

    Optional<User> findByEmail(Email email);

    boolean existsByEmail(Email email);

    boolean existsByRole(Role role);

    /** Users ordered by email. */
    Page<User> findAll(PageRequest pageRequest);

    /** Inserts a new user or updates a stored one. */
    void save(User user);
}
