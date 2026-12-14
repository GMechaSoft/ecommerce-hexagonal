-- Ordering: orders, their lines and the discounts they got. Orders are only inserted: there
-- is no cancellation, so nothing here is ever updated or deleted (docs/requirements.md).
-- Constraints repeat the domain invariants as a safety net (docs/requirements.md).

-- "order" is a reserved word in SQL.
CREATE TABLE customer_order (
    id                  UUID           NOT NULL,
    customer_id         UUID           NOT NULL,
    placed_at           TIMESTAMPTZ    NOT NULL,
    origin              VARCHAR(20)    NOT NULL,
    subtotal            NUMERIC(12, 2) NOT NULL,
    -- Sum of the applied discounts; 0 is a result of the rules, never a default (ADR 0006).
    discount_percentage INTEGER        NOT NULL,
    discount_amount     NUMERIC(12, 2) NOT NULL,
    total               NUMERIC(12, 2) NOT NULL,
    CONSTRAINT pk_customer_order PRIMARY KEY (id),
    CONSTRAINT fk_customer_order_customer FOREIGN KEY (customer_id) REFERENCES app_user (id),
    CONSTRAINT ck_customer_order_origin CHECK (origin IN ('MANUAL', 'RANDOM')),
    CONSTRAINT ck_customer_order_subtotal_positive CHECK (subtotal > 0),
    CONSTRAINT ck_customer_order_discount_percentage_range CHECK (discount_percentage BETWEEN 0 AND 100),
    CONSTRAINT ck_customer_order_discount_amount_range CHECK (discount_amount BETWEEN 0 AND subtotal),
    CONSTRAINT ck_customer_order_total CHECK (total = subtotal - discount_amount)
);

-- Counting a customer's recent orders (frequent customer) and listing their orders.
CREATE INDEX ix_customer_order_customer_placed_at ON customer_order (customer_id, placed_at);
-- Listing every order, most recent first.
CREATE INDEX ix_customer_order_placed_at ON customer_order (placed_at);

CREATE TABLE order_line (
    order_id   UUID           NOT NULL,
    -- Position in the order, from 0.
    line_no    INTEGER        NOT NULL,
    product_id UUID           NOT NULL,
    quantity   INTEGER        NOT NULL,
    -- The catalog price when the order was placed.
    unit_price NUMERIC(12, 2) NOT NULL,
    CONSTRAINT pk_order_line PRIMARY KEY (order_id, line_no),
    CONSTRAINT fk_order_line_order FOREIGN KEY (order_id) REFERENCES customer_order (id),
    CONSTRAINT fk_order_line_product FOREIGN KEY (product_id) REFERENCES product (id),
    CONSTRAINT uq_order_line_product UNIQUE (order_id, product_id),
    CONSTRAINT ck_order_line_line_no CHECK (line_no >= 0),
    CONSTRAINT ck_order_line_quantity_range CHECK (quantity BETWEEN 1 AND 1000),
    CONSTRAINT ck_order_line_unit_price_positive CHECK (unit_price > 0)
);

-- Best-selling products (reporting).
CREATE INDEX ix_order_line_product_id ON order_line (product_id);

-- One row per rule the order met, with the percentage it gave at that moment.
CREATE TABLE order_discount (
    order_id   UUID        NOT NULL,
    rule       VARCHAR(30) NOT NULL,
    percentage INTEGER     NOT NULL,
    CONSTRAINT pk_order_discount PRIMARY KEY (order_id, rule),
    CONSTRAINT fk_order_discount_order FOREIGN KEY (order_id) REFERENCES customer_order (id),
    CONSTRAINT ck_order_discount_rule CHECK (rule IN ('PROMOTION_PERIOD', 'RANDOM_ORDER', 'FREQUENT_CUSTOMER')),
    CONSTRAINT ck_order_discount_percentage_range CHECK (percentage BETWEEN 1 AND 100)
);
