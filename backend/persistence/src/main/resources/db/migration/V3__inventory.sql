-- Inventory: stock per product, apart from the product so that editing one never overwrites
-- the other (ADR 0004).

CREATE TABLE inventory_item (
    product_id UUID    NOT NULL,
    stock      INTEGER NOT NULL,
    CONSTRAINT pk_inventory_item PRIMARY KEY (product_id),
    CONSTRAINT fk_inventory_item_product FOREIGN KEY (product_id) REFERENCES product (id),
    -- Safety net: the conditional updates already keep the stock within these bounds. The upper
    -- one is StockLevel.MAX_UNITS and keeps an increase far from the INTEGER limit.
    CONSTRAINT ck_inventory_item_stock_range CHECK (stock BETWEEN 0 AND 1000000000)
);

-- Products created before this migration have no stock recorded, so they have none to sell.
INSERT INTO inventory_item (product_id, stock)
SELECT id, 0 FROM product;
