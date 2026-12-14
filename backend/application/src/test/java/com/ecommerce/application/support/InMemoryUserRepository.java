package com.ecommerce.application.support;

import com.ecommerce.domain.identity.Email;
import com.ecommerce.domain.identity.Role;
import com.ecommerce.domain.identity.User;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.identity.UserRepository;
import com.ecommerce.domain.shared.Page;
import com.ecommerce.domain.shared.PageRequest;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Fake repository for handler tests. Keeps the same instances, as a persistence context would. */
public final class InMemoryUserRepository implements UserRepository {

    private final Map<UserId, User> users = new LinkedHashMap<>();
    public int saves;

    public User add(User user) {
        users.put(user.id(), user);
        return user;
    }

    @Override
    public Optional<User> findById(UserId id) {
        return Optional.ofNullable(users.get(id));
    }

    @Override
    public List<User> findAllById(Collection<UserId> ids) {
        return ids.stream().map(users::get).filter(Objects::nonNull).toList();
    }

    @Override
    public Optional<User> findByEmail(Email email) {
        return users.values().stream().filter(u -> u.email().equals(email)).findFirst();
    }

    @Override
    public boolean existsByEmail(Email email) {
        return findByEmail(email).isPresent();
    }

    @Override
    public boolean existsByRole(Role role) {
        return users.values().stream().anyMatch(u -> u.role() == role);
    }

    @Override
    public Page<User> findAll(PageRequest request) {
        var sorted = users.values().stream().sorted(Comparator.comparing(u -> u.email().value())).toList();
        var items = sorted.stream().skip(request.offset()).limit(request.size()).toList();
        return Page.of(items, request, sorted.size());
    }

    @Override
    public void save(User user) {
        saves++;
        users.put(user.id(), user);
    }
}
