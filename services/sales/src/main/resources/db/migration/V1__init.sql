CREATE TABLE IF NOT EXISTS processed_events (
    event_id UUID PRIMARY KEY,
    event_type VARCHAR(128) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE IF NOT EXISTS shifts (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    branch_id UUID NOT NULL,
    cashier_user_id VARCHAR(128) NOT NULL,
    status VARCHAR(32) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    opening_cash NUMERIC(19, 2) NOT NULL,
    expected_cash NUMERIC(19, 2) NOT NULL,
    counted_cash NUMERIC(19, 2),
    variance_amount NUMERIC(19, 2),
    opened_at TIMESTAMPTZ NOT NULL,
    closed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_shifts_business_cashier_status
    ON shifts (business_id, cashier_user_id, branch_id, status);

CREATE TABLE IF NOT EXISTS sale_orders (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    sale_number VARCHAR(64) NOT NULL,
    shift_id UUID NOT NULL REFERENCES shifts (id),
    branch_id UUID NOT NULL,
    location_id UUID,
    cashier_user_id VARCHAR(128) NOT NULL,
    customer_id UUID,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    status VARCHAR(32) NOT NULL,
    subtotal_amount NUMERIC(19, 2) NOT NULL,
    line_discount_total NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    order_discount_amount NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    tax_amount NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    total_amount NUMERIC(19, 2) NOT NULL,
    payment_method VARCHAR(32) NOT NULL,
    payment_id UUID,
    receipt_number VARCHAR(64),
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_sale_orders_business_number UNIQUE (business_id, sale_number)
);

CREATE INDEX IF NOT EXISTS idx_sale_orders_business_status
    ON sale_orders (business_id, status);

CREATE TABLE IF NOT EXISTS sale_order_lines (
    id UUID PRIMARY KEY,
    sale_order_id UUID NOT NULL REFERENCES sale_orders (id) ON DELETE CASCADE,
    product_id UUID NOT NULL,
    variant_id UUID,
    product_name VARCHAR(200) NOT NULL,
    qty NUMERIC(19, 3) NOT NULL,
    unit_price NUMERIC(19, 2) NOT NULL,
    unit_cost NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    line_discount NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    line_total NUMERIC(19, 2) NOT NULL
);

CREATE TABLE IF NOT EXISTS receipt_sequences (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    branch_id UUID NOT NULL,
    last_sequence BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_receipt_seq_business_branch UNIQUE (business_id, branch_id)
);

CREATE TABLE IF NOT EXISTS receipts (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    sale_order_id UUID NOT NULL REFERENCES sale_orders (id) UNIQUE,
    branch_id UUID NOT NULL,
    receipt_number VARCHAR(64) NOT NULL,
    printable_payload TEXT NOT NULL,
    issued_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_receipts_business_number UNIQUE (business_id, receipt_number)
);

CREATE TABLE IF NOT EXISTS sales_returns (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    return_number VARCHAR(64) NOT NULL,
    sale_order_id UUID NOT NULL REFERENCES sale_orders (id),
    branch_id UUID NOT NULL,
    location_id UUID,
    reason VARCHAR(500),
    refund_total NUMERIC(19, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    status VARCHAR(32) NOT NULL,
    confirmed_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_sales_returns_business_number UNIQUE (business_id, return_number)
);

CREATE TABLE IF NOT EXISTS sales_return_lines (
    id UUID PRIMARY KEY,
    sales_return_id UUID NOT NULL REFERENCES sales_returns (id) ON DELETE CASCADE,
    product_id UUID NOT NULL,
    variant_id UUID,
    qty_returned NUMERIC(19, 3) NOT NULL,
    unit_price NUMERIC(19, 2) NOT NULL,
    unit_cost NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    line_total NUMERIC(19, 2) NOT NULL
);
