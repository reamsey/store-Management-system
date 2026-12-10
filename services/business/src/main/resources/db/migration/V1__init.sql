CREATE TABLE IF NOT EXISTS processed_events (
    event_id UUID PRIMARY KEY,
    event_type VARCHAR(128) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE IF NOT EXISTS businesses (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(200) NOT NULL,
    logo_media_id UUID,
    tax_id VARCHAR(64),
    default_currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    status VARCHAR(32) NOT NULL DEFAULT 'TRIAL',
    owner_user_id VARCHAR(128),
    owner_name VARCHAR(150) NOT NULL,
    owner_email VARCHAR(200) NOT NULL,
    phone VARCHAR(32),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_businesses_status ON businesses (status);

CREATE TABLE IF NOT EXISTS branches (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(200) NOT NULL,
    address VARCHAR(500),
    phone VARCHAR(32),
    headquarters BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_branches_business_code UNIQUE (business_id, code)
);

CREATE INDEX IF NOT EXISTS idx_branches_business_id ON branches (business_id);

CREATE TABLE IF NOT EXISTS business_settings (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL UNIQUE,
    receipt_footer VARCHAR(500),
    tax_rate NUMERIC(7, 4) NOT NULL DEFAULT 0.0000,
    low_stock_default_threshold INT NOT NULL DEFAULT 10,
    allow_negative_stock BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0
);
