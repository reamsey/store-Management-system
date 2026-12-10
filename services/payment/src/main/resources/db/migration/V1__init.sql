CREATE TABLE IF NOT EXISTS processed_events (
    event_id UUID PRIMARY KEY,
    event_type VARCHAR(128) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE IF NOT EXISTS payments (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    idempotency_key VARCHAR(128) NOT NULL,
    payment_number VARCHAR(64) NOT NULL,
    method VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL,
    direction VARCHAR(16) NOT NULL,
    reference_type VARCHAR(32) NOT NULL,
    reference_id UUID NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    refunded_amount NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    qr_payload VARCHAR(512),
    external_reference VARCHAR(128),
    failure_reason VARCHAR(255),
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_payments_business_idempotency UNIQUE (business_id, idempotency_key),
    CONSTRAINT uq_payments_business_number UNIQUE (business_id, payment_number)
);

CREATE INDEX IF NOT EXISTS idx_payments_business_ref
    ON payments (business_id, reference_type, reference_id);

CREATE TABLE IF NOT EXISTS refunds (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    payment_id UUID NOT NULL REFERENCES payments (id) ON DELETE CASCADE,
    amount NUMERIC(19, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    reason VARCHAR(255) NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS supplier_payments (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    purchase_order_id UUID NOT NULL,
    supplier_id UUID NOT NULL,
    payment_id UUID NOT NULL REFERENCES payments (id),
    amount NUMERIC(19, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    method VARCHAR(32) NOT NULL,
    reference_number VARCHAR(128),
    paid_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0
);
