-- Sample data for demos and the delivery video. It is NOT part of the schema: Flyway applies it
-- only when classpath:db/sample is in spring.flyway.locations (compose.yaml reads
-- FLYWAY_LOCATIONS from .env). Being repeatable, it runs after every versioned migration and
-- again whenever this file changes; every insert skips rows that already exist, so running it
-- twice changes nothing.
--
-- Customers sign in with the password Demo-2026! (README.md). There is no sample
-- administrator: the first one comes from ADMIN_EMAIL/ADMIN_PASSWORD, and the bootstrap skips
-- it when any administrator exists.
--
-- Order amounts are not typed in: they are computed below from the lines with the domain's
-- rules (docs/requirements.md): prices copied into each line, discounts added up over the
-- subtotal, the amount rounded half up to cents. Every order falls inside the default
-- promotion period (2026), so all get its 10 %.

CREATE TEMPORARY TABLE sample_customer (
    id         UUID         NOT NULL,
    email      VARCHAR(254) NOT NULL,
    full_name  VARCHAR(150) NOT NULL,
    enabled    BOOLEAN      NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL
) ON COMMIT DROP;

INSERT INTO sample_customer (id, email, full_name, enabled, created_at)
VALUES ('a1000000-0000-4000-8000-000000000001', 'ana.perez@example.com', 'Ana Pérez', TRUE, '2026-09-01 14:05:00+00'),
       ('a1000000-0000-4000-8000-000000000002', 'luis.gomez@example.com', 'Luis Gómez', TRUE, '2026-09-08 16:30:00+00'),
       ('a1000000-0000-4000-8000-000000000003', 'maria.rodriguez@example.com', 'María Rodríguez', TRUE, '2026-09-15 13:10:00+00'),
       ('a1000000-0000-4000-8000-000000000004', 'carlos.martinez@example.com', 'Carlos Martínez', TRUE, '2026-09-22 18:45:00+00'),
       ('a1000000-0000-4000-8000-000000000005', 'sofia.herrera@example.com', 'Sofía Herrera', TRUE, '2026-10-02 15:00:00+00'),
       -- Disabled after buying: their order stays in the reports.
       ('a1000000-0000-4000-8000-000000000006', 'jorge.ramirez@example.com', 'Jorge Ramírez', FALSE, '2026-10-05 17:20:00+00');

CREATE TEMPORARY TABLE sample_product (
    id          UUID           NOT NULL,
    sku         VARCHAR(40)    NOT NULL,
    name        VARCHAR(150)   NOT NULL,
    description VARCHAR(2000),
    category    VARCHAR(60)    NOT NULL,
    price       NUMERIC(12, 2) NOT NULL,
    active      BOOLEAN        NOT NULL,
    -- Stock after the sample orders; the creation audit adds the units sold back.
    stock       INTEGER        NOT NULL
) ON COMMIT DROP;

INSERT INTO sample_product (id, sku, name, description, category, price, active, stock)
VALUES ('b1000000-0000-4000-8000-000000000001', 'LAP-PRO-14', 'Portátil Pro 14', 'Portátil de 14 pulgadas con 16 GB de RAM y SSD de 512 GB.', 'Computadores', 1250.00, TRUE, 25),
       ('b1000000-0000-4000-8000-000000000002', 'LAP-AIR-13', 'Portátil Air 13', 'Portátil ligero de 13 pulgadas, 8 GB de RAM y SSD de 256 GB.', 'Computadores', 899.00, TRUE, 18),
       ('b1000000-0000-4000-8000-000000000003', 'MON-27-4K', 'Monitor 27" 4K', 'Monitor IPS de 27 pulgadas con resolución 4K y USB-C.', 'Monitores', 349.90, TRUE, 12),
       -- Sold out by the sample orders.
       ('b1000000-0000-4000-8000-000000000004', 'MON-24-FHD', 'Monitor 24" Full HD', 'Monitor de 24 pulgadas Full HD a 75 Hz.', 'Monitores', 159.00, TRUE, 0),
       ('b1000000-0000-4000-8000-000000000005', 'KEY-MECH-ES', 'Teclado mecánico', 'Teclado mecánico con distribución en español e interruptores rojos.', 'Periféricos', 89.00, TRUE, 40),
       ('b1000000-0000-4000-8000-000000000006', 'MOU-WL-01', 'Ratón inalámbrico', 'Ratón inalámbrico de 1600 DPI con receptor USB.', 'Periféricos', 19.90, TRUE, 120),
       ('b1000000-0000-4000-8000-000000000007', 'MOU-ERGO', 'Ratón ergonómico', 'Ratón vertical ergonómico con seis botones.', 'Periféricos', 39.50, TRUE, 35),
       ('b1000000-0000-4000-8000-000000000008', 'WEB-CAM-HD', 'Cámara web HD', 'Cámara web 1080p con micrófono integrado.', 'Periféricos', 59.00, TRUE, 45),
       ('b1000000-0000-4000-8000-000000000009', 'HDS-BT-PRO', 'Audífonos Bluetooth', 'Audífonos inalámbricos con cancelación de ruido.', 'Audio', 129.00, TRUE, 30),
       ('b1000000-0000-4000-8000-000000000010', 'SPK-MINI', 'Parlante portátil', 'Parlante Bluetooth resistente al agua.', 'Audio', 49.90, TRUE, 60),
       ('b1000000-0000-4000-8000-000000000011', 'CAB-USBC-1M', 'Cable USB-C 1 m', NULL, 'Accesorios', 9.90, TRUE, 500),
       ('b1000000-0000-4000-8000-000000000012', 'HUB-USBC-7', 'Hub USB-C 7 en 1', 'HDMI 4K, tres USB-A, lector SD y carga de 100 W.', 'Accesorios', 45.00, TRUE, 75),
       ('b1000000-0000-4000-8000-000000000013', 'SSD-EXT-1TB', 'Disco SSD externo 1 TB', 'Unidad SSD portátil USB 3.2 de 1 TB.', 'Almacenamiento', 109.00, TRUE, 22),
       ('b1000000-0000-4000-8000-000000000014', 'MEM-USB-64', 'Memoria USB 64 GB', NULL, 'Almacenamiento', 12.50, TRUE, 200),
       -- Discontinued after selling: it leaves the catalog but stays in the top selling report.
       ('b1000000-0000-4000-8000-000000000015', 'TAB-10', 'Tableta 10"', 'Tableta de 10 pulgadas con 64 GB.', 'Tabletas', 299.00, FALSE, 3);

-- A real user or product holding a sample email or SKU under another id would make the inserts
-- below skip it and then fail on the orders with an obscure foreign key error. Stop early instead.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM app_user u JOIN sample_customer c ON c.email = u.email WHERE u.id <> c.id)
        OR EXISTS (SELECT 1 FROM product p JOIN sample_product s ON s.sku = p.sku WHERE p.id <> s.id) THEN
        RAISE EXCEPTION 'The sample data uses emails or SKUs that already exist in this database. '
            'Load it into an empty database, or remove classpath:db/sample from FLYWAY_LOCATIONS.';
    END IF;
END
$$;

CREATE TEMPORARY TABLE sample_order (
    id          UUID        NOT NULL,
    customer_id UUID        NOT NULL,
    placed_at   TIMESTAMPTZ NOT NULL,
    origin      VARCHAR(20) NOT NULL
) ON COMMIT DROP;

INSERT INTO sample_order (id, customer_id, placed_at, origin)
VALUES ('c1000000-0000-4000-8000-000000000001', 'a1000000-0000-4000-8000-000000000002', '2026-10-20 15:12:00+00', 'MANUAL'),
       ('c1000000-0000-4000-8000-000000000002', 'a1000000-0000-4000-8000-000000000006', '2026-10-25 19:40:00+00', 'MANUAL'),
       ('c1000000-0000-4000-8000-000000000003', 'a1000000-0000-4000-8000-000000000003', '2026-10-28 14:05:00+00', 'MANUAL'),
       ('c1000000-0000-4000-8000-000000000004', 'a1000000-0000-4000-8000-000000000001', '2026-11-02 16:20:00+00', 'MANUAL'),
       ('c1000000-0000-4000-8000-000000000005', 'a1000000-0000-4000-8000-000000000004', '2026-11-05 21:33:00+00', 'RANDOM'),
       ('c1000000-0000-4000-8000-000000000006', 'a1000000-0000-4000-8000-000000000001', '2026-11-10 13:48:00+00', 'MANUAL'),
       ('c1000000-0000-4000-8000-000000000007', 'a1000000-0000-4000-8000-000000000002', '2026-11-15 17:02:00+00', 'MANUAL'),
       ('c1000000-0000-4000-8000-000000000008', 'a1000000-0000-4000-8000-000000000001', '2026-11-18 20:15:00+00', 'RANDOM'),
       ('c1000000-0000-4000-8000-000000000009', 'a1000000-0000-4000-8000-000000000003', '2026-11-20 15:55:00+00', 'MANUAL'),
       -- From here Ana has 3 orders in the previous 30 days: frequent customer.
       ('c1000000-0000-4000-8000-000000000010', 'a1000000-0000-4000-8000-000000000001', '2026-11-25 14:30:00+00', 'MANUAL'),
       ('c1000000-0000-4000-8000-000000000011', 'a1000000-0000-4000-8000-000000000002', '2026-12-01 18:10:00+00', 'MANUAL'),
       ('c1000000-0000-4000-8000-000000000012', 'a1000000-0000-4000-8000-000000000004', '2026-12-03 22:05:00+00', 'MANUAL'),
       ('c1000000-0000-4000-8000-000000000013', 'a1000000-0000-4000-8000-000000000001', '2026-12-05 16:45:00+00', 'MANUAL'),
       ('c1000000-0000-4000-8000-000000000014', 'a1000000-0000-4000-8000-000000000003', '2026-12-08 13:25:00+00', 'MANUAL'),
       ('c1000000-0000-4000-8000-000000000015', 'a1000000-0000-4000-8000-000000000002', '2026-12-10 19:50:00+00', 'RANDOM'),
       ('c1000000-0000-4000-8000-000000000016', 'a1000000-0000-4000-8000-000000000005', '2026-12-11 15:35:00+00', 'MANUAL'),
       -- Promotion, random order and frequent customer at once: 65 %.
       ('c1000000-0000-4000-8000-000000000017', 'a1000000-0000-4000-8000-000000000001', '2026-12-12 21:00:00+00', 'RANDOM');

CREATE TEMPORARY TABLE sample_line (
    order_id UUID        NOT NULL,
    line_no  INTEGER     NOT NULL,
    sku      VARCHAR(40) NOT NULL,
    quantity INTEGER     NOT NULL
) ON COMMIT DROP;

INSERT INTO sample_line (order_id, line_no, sku, quantity)
VALUES ('c1000000-0000-4000-8000-000000000001', 0, 'LAP-AIR-13', 1),
       ('c1000000-0000-4000-8000-000000000002', 0, 'TAB-10', 1),
       ('c1000000-0000-4000-8000-000000000002', 1, 'MOU-WL-01', 1),
       ('c1000000-0000-4000-8000-000000000003', 0, 'TAB-10', 3),
       ('c1000000-0000-4000-8000-000000000003', 1, 'CAB-USBC-1M', 2),
       ('c1000000-0000-4000-8000-000000000004', 0, 'LAP-PRO-14', 1),
       ('c1000000-0000-4000-8000-000000000004', 1, 'MOU-WL-01', 1),
       ('c1000000-0000-4000-8000-000000000005', 0, 'MEM-USB-64', 3),
       ('c1000000-0000-4000-8000-000000000005', 1, 'SPK-MINI', 1),
       ('c1000000-0000-4000-8000-000000000006', 0, 'CAB-USBC-1M', 3),
       ('c1000000-0000-4000-8000-000000000006', 1, 'HUB-USBC-7', 1),
       ('c1000000-0000-4000-8000-000000000007', 0, 'MON-24-FHD', 2),
       ('c1000000-0000-4000-8000-000000000007', 1, 'CAB-USBC-1M', 2),
       ('c1000000-0000-4000-8000-000000000008', 0, 'SPK-MINI', 2),
       ('c1000000-0000-4000-8000-000000000008', 1, 'MEM-USB-64', 3),
       ('c1000000-0000-4000-8000-000000000009', 0, 'LAP-PRO-14', 1),
       ('c1000000-0000-4000-8000-000000000009', 1, 'HUB-USBC-7', 1),
       ('c1000000-0000-4000-8000-000000000009', 2, 'MOU-WL-01', 2),
       ('c1000000-0000-4000-8000-000000000010', 0, 'MON-27-4K', 2),
       ('c1000000-0000-4000-8000-000000000011', 0, 'SSD-EXT-1TB', 1),
       ('c1000000-0000-4000-8000-000000000011', 1, 'WEB-CAM-HD', 1),
       ('c1000000-0000-4000-8000-000000000012', 0, 'MON-24-FHD', 3),
       ('c1000000-0000-4000-8000-000000000012', 1, 'KEY-MECH-ES', 2),
       ('c1000000-0000-4000-8000-000000000012', 2, 'MOU-WL-01', 2),
       ('c1000000-0000-4000-8000-000000000013', 0, 'KEY-MECH-ES', 1),
       ('c1000000-0000-4000-8000-000000000013', 1, 'MOU-ERGO', 1),
       ('c1000000-0000-4000-8000-000000000014', 0, 'MON-27-4K', 1),
       ('c1000000-0000-4000-8000-000000000015', 0, 'MOU-WL-01', 3),
       ('c1000000-0000-4000-8000-000000000016', 0, 'HDS-BT-PRO', 1),
       ('c1000000-0000-4000-8000-000000000017', 0, 'HDS-BT-PRO', 1),
       ('c1000000-0000-4000-8000-000000000017', 1, 'CAB-USBC-1M', 2);

-- The discounts each order earns: the promotion always, the random order rule for RANDOM, and
-- frequent customer with at least 3 orders of the same customer in the previous 30 days.
CREATE TEMPORARY TABLE sample_discount ON COMMIT DROP AS
SELECT o.id AS order_id, 'PROMOTION_PERIOD' AS rule, 10 AS percentage
FROM sample_order o
UNION ALL
SELECT o.id, 'RANDOM_ORDER', 50
FROM sample_order o
WHERE o.origin = 'RANDOM'
UNION ALL
SELECT o.id, 'FREQUENT_CUSTOMER', 5
FROM sample_order o
WHERE (SELECT count(*)
       FROM sample_order earlier
       WHERE earlier.customer_id = o.customer_id
         AND earlier.placed_at >= o.placed_at - INTERVAL '30 days'
         AND earlier.placed_at < o.placed_at) >= 3;

CREATE TEMPORARY TABLE sample_order_amount ON COMMIT DROP AS
SELECT o.id AS order_id,
       sum(l.quantity * p.price)                                        AS subtotal,
       (SELECT sum(d.percentage) FROM sample_discount d WHERE d.order_id = o.id) AS discount_percentage
FROM sample_order o
JOIN sample_line l ON l.order_id = o.id
JOIN sample_product p ON p.sku = l.sku
GROUP BY o.id;

-- Identity: customers, with the hash of Demo-2026! (BCrypt, cost 10).
INSERT INTO app_user (id, email, full_name, password_hash, role, enabled, created_at, version)
SELECT id, email, full_name, '{bcrypt}$2a$10$DqcCTp/eptwTIk1hscBNru8H9yL5e4JtdLXTq19AXPrThFKkGzDzG',
       'CUSTOMER', enabled, created_at, 0
FROM sample_customer
ON CONFLICT DO NOTHING;

-- Catalog and inventory. The products are created the day before the first order.
INSERT INTO product (id, sku, name, description, category, price, active, created_at, version)
SELECT id, sku, name, description, category, price, active, '2026-10-01 12:00:00+00', 0
FROM sample_product
ON CONFLICT DO NOTHING;

INSERT INTO inventory_item (product_id, stock)
SELECT id, stock
FROM sample_product
ON CONFLICT DO NOTHING;

-- Orders, their lines (with the product copied in) and their discounts.
INSERT INTO customer_order (id, customer_id, placed_at, origin, subtotal, discount_percentage, discount_amount,
                            total)
SELECT o.id, o.customer_id, o.placed_at, o.origin, a.subtotal, a.discount_percentage,
       round(a.subtotal * a.discount_percentage / 100, 2),
       a.subtotal - round(a.subtotal * a.discount_percentage / 100, 2)
FROM sample_order o
JOIN sample_order_amount a ON a.order_id = o.id
ON CONFLICT DO NOTHING;

INSERT INTO order_line (order_id, line_no, product_id, sku, product_name, quantity, unit_price)
SELECT l.order_id, l.line_no, p.id, p.sku, p.name, l.quantity, p.price
FROM sample_line l
JOIN sample_product p ON p.sku = l.sku
ON CONFLICT DO NOTHING;

INSERT INTO order_discount (order_id, rule, percentage)
SELECT order_id, rule, percentage
FROM sample_discount
ON CONFLICT DO NOTHING;

-- Audit trail of the same story (ADR 0009). Every entry says it comes from the sample data;
-- the ids derive from what they record, so a second run finds them. Actions of the
-- administrator have no actor, because the administrator does not exist yet.
INSERT INTO audit_entry (id, occurred_at, actor_id, action, target_type, target_id, details)
SELECT md5('sample:registered:' || c.id)::uuid, c.created_at, c.id, 'USER_REGISTERED', 'USER', c.id::text,
       '{"source": "sample-data"}'::jsonb
FROM sample_customer c
UNION ALL
SELECT md5('sample:product:' || p.id)::uuid, '2026-10-01 12:00:00+00', NULL, 'PRODUCT_CREATED', 'PRODUCT',
       p.id::text,
       jsonb_build_object('sku', p.sku,
                          'initialStock', (p.stock + coalesce((SELECT sum(l.quantity)
                                                              FROM sample_line l
                                                              WHERE l.sku = p.sku), 0))::text,
                          'source', 'sample-data')
FROM sample_product p
UNION ALL
SELECT md5('sample:order:' || o.id)::uuid, o.placed_at, o.customer_id, 'ORDER_PLACED', 'ORDER', o.id::text,
       jsonb_build_object('origin', o.origin,
                          'lines', (SELECT count(*) FROM sample_line l WHERE l.order_id = o.id)::text,
                          'discountPercentage', a.discount_percentage::text,
                          'total', (a.subtotal - round(a.subtotal * a.discount_percentage / 100, 2))::text,
                          'source', 'sample-data')
FROM sample_order o
JOIN sample_order_amount a ON a.order_id = o.id
UNION ALL
SELECT md5('sample:deactivated:TAB-10')::uuid, '2026-12-01 13:00:00+00', NULL, 'PRODUCT_DEACTIVATED', 'PRODUCT',
       'b1000000-0000-4000-8000-000000000015', '{"source": "sample-data"}'::jsonb
UNION ALL
SELECT md5('sample:disabled:jorge')::uuid, '2026-11-30 15:00:00+00', NULL, 'USER_DISABLED', 'USER',
       'a1000000-0000-4000-8000-000000000006', '{"source": "sample-data"}'::jsonb
UNION ALL
SELECT md5('sample:login-failed:luis')::uuid, '2026-12-09 23:15:00+00', NULL, 'LOGIN_FAILED', 'USER',
       'a1000000-0000-4000-8000-000000000002',
       '{"email": "luis.gomez@example.com", "reason": "WRONG_PASSWORD", "source": "sample-data"}'::jsonb
ON CONFLICT DO NOTHING;
