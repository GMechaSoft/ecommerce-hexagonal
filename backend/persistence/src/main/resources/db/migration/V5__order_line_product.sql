-- Each order line keeps the SKU and name the product had when the order was placed, as it
-- already keeps the price: the order reads on its own, and renaming a product later never
-- changes it.

ALTER TABLE order_line
    ADD COLUMN sku          VARCHAR(40),
    ADD COLUMN product_name VARCHAR(150);

-- Lines placed before this migration take the product's current SKU and name: the SKU never
-- changes, and the name is the best value left.
UPDATE order_line l
SET sku          = p.sku,
    product_name = p.name
FROM product p
WHERE p.id = l.product_id;

ALTER TABLE order_line
    ALTER COLUMN sku SET NOT NULL,
    ALTER COLUMN product_name SET NOT NULL,
    -- Same rules as the product table.
    ADD CONSTRAINT ck_order_line_sku_format CHECK (sku ~ '^[A-Z0-9][A-Z0-9-]{1,39}$'),
    ADD CONSTRAINT ck_order_line_product_name_not_blank CHECK (btrim(product_name) <> '');
