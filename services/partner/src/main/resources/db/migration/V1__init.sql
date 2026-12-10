CREATE TABLE IF NOT EXISTS processed_events (
    event_id UUID PRIMARY KEY,
    event_type VARCHAR(128) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE IF NOT EXISTS suppliers (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(150) NOT NULL,
    phone VARCHAR(32),
    email VARCHAR(200),
    address VARCHAR(255),
    tax_id VARCHAR(64),
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_suppliers_business_code UNIQUE (business_id, code)
);

CREATE INDEX IF NOT EXISTS idx_suppliers_business_id ON suppliers (business_id);

CREATE TABLE IF NOT EXISTS customers (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(150) NOT NULL,
    phone VARCHAR(32),
    email VARCHAR(200),
    address VARCHAR(255),
    tax_id VARCHAR(64),
    credit_limit NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_customers_business_code UNIQUE (business_id, code)
);

CREATE INDEX IF NOT EXISTS idx_customers_business_id ON customers (business_id);

CREATE TABLE IF NOT EXISTS contact_persons (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    partner_type VARCHAR(32) NOT NULL,
    partner_id UUID NOT NULL,
    name VARCHAR(150) NOT NULL,
    role_title VARCHAR(100),
    phone VARCHAR(32),
    email VARCHAR(200),
    primary_contact BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_contact_persons_partner
    ON contact_persons (business_id, partner_type, partner_id);
