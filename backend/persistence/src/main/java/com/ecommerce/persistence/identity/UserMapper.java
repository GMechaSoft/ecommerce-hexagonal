package com.ecommerce.persistence.identity;

import com.ecommerce.domain.identity.Email;
import com.ecommerce.domain.identity.PasswordHash;
import com.ecommerce.domain.identity.User;
import com.ecommerce.domain.identity.UserId;

/** Hand-written mapping between the domain user and its row (ADR 0004). Stateless. */
final class UserMapper {

    private UserMapper() {
    }

    static User toDomain(UserEntity entity) {
        return User.reconstitute(
                new UserId(entity.id),
                new Email(entity.email),
                entity.fullName,
                new PasswordHash(entity.passwordHash),
                entity.role,
                entity.enabled,
                entity.createdAt);
    }

    /** A new row; its version starts at 0 when it is persisted. */
    static UserEntity toEntity(User user) {
        var entity = new UserEntity();
        entity.id = user.id().value();
        entity.createdAt = user.createdAt();
        copyInto(user, entity);
        return entity;
    }

    /**
     * Copies what may change into a managed row, keeping its id, creation time and version, so
     * that optimistic locking still works.
     */
    static void copyInto(User user, UserEntity entity) {
        entity.email = user.email().value();
        entity.fullName = user.fullName();
        entity.passwordHash = user.passwordHash().value();
        entity.role = user.role();
        entity.enabled = user.isEnabled();
    }
}
