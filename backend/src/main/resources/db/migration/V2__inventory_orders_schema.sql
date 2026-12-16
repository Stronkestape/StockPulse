CREATE TABLE partners (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    type VARCHAR(16) NOT NULL CHECK (type IN ('SUPPLIER', 'CUSTOMER', 'STORE')),
    name VARCHAR(160) NOT NULL,
    tax_number VARCHAR(32),
    email VARCHAR(255),
    phone VARCHAR(32),
    address VARCHAR(255),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX uq_partners_tax_number
    ON partners (tax_number)
    WHERE tax_number IS NOT NULL;

CREATE INDEX idx_partners_type_name
    ON partners (type, name);

CREATE TABLE products (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sku VARCHAR(64) NOT NULL UNIQUE CHECK (sku = UPPER(sku)),
    barcode VARCHAR(64),
    name VARCHAR(160) NOT NULL,
    category VARCHAR(64),
    description TEXT,
    unit VARCHAR(16) NOT NULL DEFAULT 'PCS',
    weight_grams INT CHECK (weight_grams IS NULL OR weight_grams >= 0),
    color VARCHAR(32),
    purchase_price NUMERIC(12, 2) NOT NULL CHECK (purchase_price >= 0),
    retail_price NUMERIC(12, 2) NOT NULL CHECK (retail_price >= 0),
    currency VARCHAR(3) NOT NULL DEFAULT 'HUF' CHECK (currency ~ '^[A-Z]{3}$'),
    min_stock INT NOT NULL DEFAULT 0 CHECK (min_stock >= 0),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    version INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX uq_products_barcode
    ON products (barcode)
    WHERE barcode IS NOT NULL;

CREATE TABLE stock_levels (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    warehouse_id BIGINT NOT NULL REFERENCES warehouses(id) ON DELETE RESTRICT,
    product_id BIGINT NOT NULL REFERENCES products(id) ON DELETE RESTRICT,
    quantity INT NOT NULL DEFAULT 0 CHECK (quantity >= 0),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_stock_levels_warehouse_product UNIQUE (warehouse_id, product_id)
);

CREATE INDEX idx_stock_levels_product_id
    ON stock_levels (product_id);

CREATE TABLE orders (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    warehouse_id BIGINT NOT NULL REFERENCES warehouses(id) ON DELETE RESTRICT,
    partner_id BIGINT NOT NULL REFERENCES partners(id) ON DELETE RESTRICT,
    order_number VARCHAR(64) NOT NULL UNIQUE,
    type VARCHAR(16) NOT NULL CHECK (type IN ('INBOUND', 'OUTBOUND')),
    status VARCHAR(16) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'SUBMITTED', 'APPROVED', 'FULFILLED', 'REJECTED', 'CANCELLED')),
    currency VARCHAR(3) NOT NULL DEFAULT 'HUF' CHECK (currency ~ '^[A-Z]{3}$'),
    notes TEXT,
    rejection_reason TEXT,
    version INT NOT NULL DEFAULT 0,
    created_by BIGINT NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    approved_by BIGINT REFERENCES users(id) ON DELETE RESTRICT,
    approved_at TIMESTAMPTZ,
    fulfilled_by BIGINT REFERENCES users(id) ON DELETE RESTRICT,
    fulfilled_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_orders_warehouse_status
    ON orders (warehouse_id, status);

CREATE INDEX idx_orders_partner_id
    ON orders (partner_id);

CREATE TABLE order_items (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id BIGINT NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    product_id BIGINT NOT NULL REFERENCES products(id) ON DELETE RESTRICT,
    quantity INT NOT NULL CHECK (quantity > 0),
    unit_price NUMERIC(12, 2) NOT NULL CHECK (unit_price >= 0),
    CONSTRAINT uq_order_items_order_product UNIQUE (order_id, product_id)
);

CREATE INDEX idx_order_items_product_id
    ON order_items (product_id);

CREATE TABLE stock_movements (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    warehouse_id BIGINT NOT NULL REFERENCES warehouses(id) ON DELETE RESTRICT,
    product_id BIGINT NOT NULL REFERENCES products(id) ON DELETE RESTRICT,
    order_id BIGINT REFERENCES orders(id) ON DELETE RESTRICT,
    transfer_group_id UUID,
    type VARCHAR(16) NOT NULL CHECK (type IN ('IN', 'OUT', 'TRANSFER_IN', 'TRANSFER_OUT', 'ADJUSTMENT')),
    delta INT NOT NULL,
    quantity_after INT NOT NULL CHECK (quantity_after >= 0),
    note TEXT,
    actor_id BIGINT NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_stock_movements_delta_sign CHECK (
        (type IN ('IN', 'TRANSFER_IN') AND delta > 0) OR
        (type IN ('OUT', 'TRANSFER_OUT') AND delta < 0) OR
        (type = 'ADJUSTMENT' AND delta <> 0)
    ),
    CONSTRAINT chk_stock_movements_transfer_group CHECK (
        (type IN ('TRANSFER_IN', 'TRANSFER_OUT') AND transfer_group_id IS NOT NULL) OR
        (type NOT IN ('TRANSFER_IN', 'TRANSFER_OUT') AND transfer_group_id IS NULL)
    )
);

CREATE INDEX idx_stock_movements_warehouse_created
    ON stock_movements (warehouse_id, created_at DESC);

CREATE INDEX idx_stock_movements_product_created
    ON stock_movements (product_id, created_at DESC);

CREATE INDEX idx_stock_movements_order_id
    ON stock_movements (order_id)
    WHERE order_id IS NOT NULL;

CREATE INDEX idx_stock_movements_transfer_group
    ON stock_movements (transfer_group_id)
    WHERE transfer_group_id IS NOT NULL;

CREATE OR REPLACE FUNCTION prevent_stock_movement_modification()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'stock_movements is append-only: % is not allowed', TG_OP;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_stock_movements_append_only
    BEFORE UPDATE OR DELETE ON stock_movements
    FOR EACH ROW
    EXECUTE FUNCTION prevent_stock_movement_modification();

CREATE TABLE idempotency_keys (
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    idempotency_key VARCHAR(128) NOT NULL,
    endpoint VARCHAR(128) NOT NULL,
    request_hash VARCHAR(64) NOT NULL,
    response_status INT,
    response_body JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    expires_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (user_id, idempotency_key)
);

CREATE INDEX idx_idempotency_keys_expires_at
    ON idempotency_keys (expires_at);
