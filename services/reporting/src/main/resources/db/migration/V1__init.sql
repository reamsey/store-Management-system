CREATE TABLE IF NOT EXISTS processed_events (
    event_id UUID PRIMARY KEY,
    event_type VARCHAR(128) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE IF NOT EXISTS daily_sales_summaries (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    report_date DATE NOT NULL,
    branch_id UUID NOT NULL,
    cashier_id VARCHAR(128) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    sale_count INT NOT NULL DEFAULT 0,
    gross_revenue NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    discount_total NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    tax_total NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    cogs_total NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    gross_profit NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_daily_sales_key UNIQUE (business_id, report_date, branch_id, cashier_id, currency)
);

CREATE TABLE IF NOT EXISTS daily_product_sales (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    report_date DATE NOT NULL,
    product_id UUID NOT NULL,
    qty_sold NUMERIC(19, 3) NOT NULL DEFAULT 0,
    revenue_total NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    cogs_total NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_daily_product_sales_key UNIQUE (business_id, report_date, product_id)
);

CREATE TABLE IF NOT EXISTS daily_purchase_summaries (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    report_date DATE NOT NULL,
    branch_id UUID NOT NULL,
    receipt_count INT NOT NULL DEFAULT 0,
    total_cost NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_daily_purchase_key UNIQUE (business_id, report_date, branch_id)
);

CREATE TABLE IF NOT EXISTS stock_snapshots (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    location_id UUID NOT NULL,
    product_id UUID NOT NULL,
    variant_id UUID,
    on_hand NUMERIC(19, 3) NOT NULL DEFAULT 0,
    available NUMERIC(19, 3) NOT NULL DEFAULT 0,
    unit_cost NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    low_stock BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_stock_snapshots_lookup
    ON stock_snapshots (business_id, location_id, product_id, variant_id);

CREATE TABLE IF NOT EXISTS daily_payment_summaries (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    report_date DATE NOT NULL,
    payment_method VARCHAR(32) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    collected_total NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    refunded_total NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    net_total NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_daily_payment_key UNIQUE (business_id, report_date, payment_method, currency)
);
