-- Catalog: products. Stock is not here: it gets its own table with inventory (ADR 0004).
-- Constraints repeat the domain invariants as a safety net (docs/requirements.md).

CREATE TABLE product (
    id          UUID          NOT NULL,
    sku         VARCHAR(40)   NOT NULL,
    name        VARCHAR(150)  NOT NULL,
    -- Optional: absent is NULL, never an empty string (ADR 0006).
    description VARCHAR(2000),
    category    VARCHAR(60)   NOT NULL,
    price       NUMERIC(12, 2) NOT NULL,
    active      BOOLEAN       NOT NULL,
    created_at  TIMESTAMPTZ   NOT NULL,
    -- Optimistic locking for edits (@Version).
    version     BIGINT        NOT NULL,
    CONSTRAINT pk_product PRIMARY KEY (id),
    -- The domain upper-cases SKUs, so a plain unique constraint is case-insensitive.
    CONSTRAINT uq_product_sku UNIQUE (sku),
    CONSTRAINT ck_product_sku_format CHECK (sku ~ '^[A-Z0-9][A-Z0-9-]{1,39}$'),
    CONSTRAINT ck_product_name_not_blank CHECK (btrim(name) <> ''),
    CONSTRAINT ck_product_description_not_blank CHECK (description IS NULL OR btrim(description) <> ''),
    CONSTRAINT ck_product_category_not_blank CHECK (btrim(category) <> ''),
    CONSTRAINT ck_product_price_positive CHECK (price > 0)
);

-- Searches compare the category ignoring case, and customers only see active products.
CREATE INDEX ix_product_category ON product (lower(category));
CREATE INDEX ix_product_active_price ON product (active, price);
