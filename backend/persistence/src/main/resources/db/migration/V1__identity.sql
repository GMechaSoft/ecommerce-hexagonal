-- Identity: users and the audit log (ADR 0009), created together because registration and
-- login are the first audited actions.
--
-- Constraints repeat the simple domain invariants as a safety net (docs/requirements.md);
-- the domain is still where values are validated. Required columns are NOT NULL with no
-- default (ADR 0006), and ids come from the domain, never from the database (ADR 0004).

CREATE TABLE app_user (
    id            UUID         NOT NULL,
    email         VARCHAR(254) NOT NULL,
    full_name     VARCHAR(150) NOT NULL,
    -- Encoded hash with its algorithm prefix ({bcrypt}...): 68 characters today.
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    enabled       BOOLEAN      NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL,
    -- Optimistic locking for edits (@Version); starts at 0 when the entity is inserted.
    version       BIGINT       NOT NULL,
    CONSTRAINT pk_app_user PRIMARY KEY (id),
    -- The domain lower-cases emails, so a plain unique constraint is case-insensitive.
    CONSTRAINT uq_app_user_email UNIQUE (email),
    CONSTRAINT ck_app_user_email_lower_case CHECK (email = lower(email)),
    CONSTRAINT ck_app_user_full_name_not_blank CHECK (btrim(full_name) <> ''),
    CONSTRAINT ck_app_user_role CHECK (role IN ('ADMIN', 'CUSTOMER'))
);

-- Insert-only: the adapter exposes no update or delete. Users are disabled, never deleted,
-- so actor_id can reference app_user.
CREATE TABLE audit_entry (
    id          UUID        NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    -- Null only when no user is identified, such as a failed login.
    actor_id    UUID,
    -- No CHECK on the action: the enum grows with every feature, and a CHECK would need a
    -- migration each time. The domain enum is the source of truth.
    action      VARCHAR(50) NOT NULL,
    target_type VARCHAR(50),
    target_id   VARCHAR(100),
    details     JSONB,
    CONSTRAINT pk_audit_entry PRIMARY KEY (id),
    CONSTRAINT fk_audit_entry_actor FOREIGN KEY (actor_id) REFERENCES app_user (id),
    -- A target is a type and an id together, or nothing.
    CONSTRAINT ck_audit_entry_target CHECK ((target_type IS NULL) = (target_id IS NULL))
);

CREATE INDEX ix_audit_entry_occurred_at ON audit_entry (occurred_at);
CREATE INDEX ix_audit_entry_actor_id ON audit_entry (actor_id);
