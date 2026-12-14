package com.ecommerce.persistence.identity;

import com.ecommerce.domain.identity.Email;
import com.ecommerce.domain.identity.Role;
import com.ecommerce.domain.identity.User;
import com.ecommerce.domain.identity.UserId;
import com.ecommerce.domain.identity.UserRepository;
import com.ecommerce.domain.shared.Page;
import com.ecommerce.domain.shared.PageRequest;
import jakarta.persistence.EntityManager;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * {@link UserRepository} on JPA. Uses the {@link EntityManager} directly: the queries are few,
 * and a Spring Data interface would have to be public for {@code composition} to wire it.
 */
public class JpaUserRepository implements UserRepository {

    private final EntityManager entityManager;

    public JpaUserRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public Optional<User> findById(UserId id) {
        return Optional.ofNullable(entityManager.find(UserEntity.class, id.value())).map(UserMapper::toDomain);
    }

    @Override
    public List<User> findAllById(Collection<UserId> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return entityManager.createQuery("SELECT u FROM UserEntity u WHERE u.id IN :ids", UserEntity.class)
                .setParameter("ids", ids.stream().map(UserId::value).toList())
                .getResultStream()
                .map(UserMapper::toDomain)
                .toList();
    }

    @Override
    public Optional<User> findByEmail(Email email) {
        return entityManager.createQuery("SELECT u FROM UserEntity u WHERE u.email = :email", UserEntity.class)
                .setParameter("email", email.value())
                .getResultStream()
                .findFirst()
                .map(UserMapper::toDomain);
    }

    @Override
    public boolean existsByEmail(Email email) {
        return !entityManager.createQuery("SELECT u.id FROM UserEntity u WHERE u.email = :email", Object.class)
                .setParameter("email", email.value())
                .setMaxResults(1)
                .getResultList()
                .isEmpty();
    }

    @Override
    public boolean existsByRole(Role role) {
        return !entityManager.createQuery("SELECT u.id FROM UserEntity u WHERE u.role = :role", Object.class)
                .setParameter("role", role)
                .setMaxResults(1)
                .getResultList()
                .isEmpty();
    }

    @Override
    public Page<User> findAll(PageRequest pageRequest) {
        var items = entityManager.createQuery("SELECT u FROM UserEntity u ORDER BY u.email", UserEntity.class)
                .setFirstResult(Math.toIntExact(pageRequest.offset()))
                .setMaxResults(pageRequest.size())
                .getResultStream()
                .map(UserMapper::toDomain)
                .toList();
        var total = entityManager.createQuery("SELECT count(u) FROM UserEntity u", Long.class).getSingleResult();
        return Page.of(items, pageRequest, total);
    }

    /** Inserts a new row, or copies the changes into the managed one (ADR 0004). */
    @Override
    public void save(User user) {
        var managed = entityManager.find(UserEntity.class, user.id().value());
        if (managed == null) {
            entityManager.persist(UserMapper.toEntity(user));
        } else {
            UserMapper.copyInto(user, managed);
        }
    }
}
