CREATE TABLE IF NOT EXISTS processed_events (
    event_id UUID PRIMARY KEY,
    event_type VARCHAR(128) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE IF NOT EXISTS purchase_orders (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    order_number VARCHAR(64) NOT NULL,
    supplier_id UUID NOT NULL,
    branch_id UUID NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    status VARCHAR(32) NOT NULL,
    expected_date DATE,
    total_amount NUMERIC(19, 2) NOT NULL,
    notes VARCHAR(500),
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_purchase_orders_business_number UNIQUE (business_id, order_number)
);

CREATE INDEX IF NOT EXISTS idx_purchase_orders_business_status
    ON purchase_orders (business_id, status);

CREATE TABLE IF NOT EXISTS purchase_order_lines (
    id UUID PRIMARY KEY,
    purchase_order_id UUID NOT NULL REFERENCES purchase_orders (id) ON DELETE CASCADE,
    product_id UUID NOT NULL,
    variant_id UUID,
    qty_ordered NUMERIC(19, 3) NOT NULL,
    qty_received NUMERIC(19, 3) NOT NULL DEFAULT 0,
    unit_cost NUMERIC(19, 2) NOT NULL,
    line_total NUMERIC(19, 2) NOT NULL
);

CREATE TABLE IF NOT EXISTS goods_receipts (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    receipt_number VARCHAR(64) NOT NULL,
    purchase_order_id UUID NOT NULL REFERENCES purchase_orders (id),
    branch_id UUID NOT NULL,
    location_id UUID NOT NULL,
    status VARCHAR(32) NOT NULL,
    notes VARCHAR(500),
    confirmed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_goods_receipts_business_number UNIQUE (business_id, receipt_number)
);

CREATE INDEX IF NOT EXISTS idx_goods_receipts_business_po
    ON goods_receipts (business_id, purchase_order_id);

CREATE TABLE IF NOT EXISTS goods_receipt_lines (
    id UUID PRIMARY KEY,
    goods_receipt_id UUID NOT NULL REFERENCES goods_receipts (id) ON DELETE CASCADE,
    product_id UUID NOT NULL,
    variant_id UUID,
    qty_received NUMERIC(19, 3) NOT NULL,
    unit_cost NUMERIC(19, 2) NOT NULL
);

CREATE TABLE IF NOT EXISTS purchase_returns (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    return_number VARCHAR(64) NOT NULL,
    purchase_order_id UUID REFERENCES purchase_orders (id),
    supplier_id UUID NOT NULL,
    branch_id UUID NOT NULL,
    location_id UUID NOT NULL,
    reason VARCHAR(500),
    status VARCHAR(32) NOT NULL,
    confirmed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_purchase_returns_business_number UNIQUE (business_id, return_number)
);

CREATE INDEX IF NOT EXISTS idx_purchase_returns_business_id
    ON purchase_returns (business_id);

CREATE TABLE IF NOT EXISTS purchase_return_lines (
    id UUID PRIMARY KEY,
    purchase_return_id UUID NOT NULL REFERENCES purchase_returns (id) ON DELETE CASCADE,
    product_id UUID NOT NULL,
    variant_id UUID,
    qty_returned NUMERIC(19, 3) NOT NULL,
    unit_cost NUMERIC(19, 2) NOT NULL
);
