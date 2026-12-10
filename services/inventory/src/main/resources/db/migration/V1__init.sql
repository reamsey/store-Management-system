CREATE TABLE IF NOT EXISTS processed_events (
    event_id UUID PRIMARY KEY,
    event_type VARCHAR(128) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE IF NOT EXISTS warehouse_locations (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    branch_id UUID NOT NULL,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(150) NOT NULL,
    default_location BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_warehouse_locations_business_code UNIQUE (business_id, code)
);

CREATE INDEX IF NOT EXISTS idx_warehouse_locations_business_branch
    ON warehouse_locations (business_id, branch_id);

CREATE TABLE IF NOT EXISTS stock_balances (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    location_id UUID NOT NULL REFERENCES warehouse_locations (id),
    product_id UUID NOT NULL,
    variant_id UUID,
    on_hand NUMERIC(19, 3) NOT NULL DEFAULT 0,
    reserved NUMERIC(19, 3) NOT NULL DEFAULT 0,
    available NUMERIC(19, 3) NOT NULL DEFAULT 0,
    reorder_level NUMERIC(19, 3) NOT NULL DEFAULT 5.000,
    average_unit_cost NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_stock_balances_lookup
    ON stock_balances (business_id, location_id, product_id, variant_id);

CREATE TABLE IF NOT EXISTS stock_movements (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    location_id UUID NOT NULL REFERENCES warehouse_locations (id),
    product_id UUID NOT NULL,
    variant_id UUID,
    movement_type VARCHAR(32) NOT NULL,
    reference_type VARCHAR(64) NOT NULL,
    reference_id UUID NOT NULL,
    qty NUMERIC(19, 3) NOT NULL,
    unit_cost NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    balance_after NUMERIC(19, 3) NOT NULL,
    notes VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_stock_movements_business_product
    ON stock_movements (business_id, product_id, created_at DESC);

CREATE TABLE IF NOT EXISTS stock_adjustments (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    location_id UUID NOT NULL REFERENCES warehouse_locations (id),
    product_id UUID NOT NULL,
    variant_id UUID,
    delta_qty NUMERIC(19, 3) NOT NULL,
    reason VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS stock_transfers (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    from_location_id UUID NOT NULL REFERENCES warehouse_locations (id),
    to_location_id UUID NOT NULL REFERENCES warehouse_locations (id),
    product_id UUID NOT NULL,
    variant_id UUID,
    qty NUMERIC(19, 3) NOT NULL,
    status VARCHAR(32) NOT NULL,
    notes VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS stock_counts (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    location_id UUID NOT NULL REFERENCES warehouse_locations (id),
    product_id UUID NOT NULL,
    variant_id UUID,
    system_qty NUMERIC(19, 3) NOT NULL,
    counted_qty NUMERIC(19, 3) NOT NULL,
    variance_qty NUMERIC(19, 3) NOT NULL,
    status VARCHAR(32) NOT NULL,
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0
);
