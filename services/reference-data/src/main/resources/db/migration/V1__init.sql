CREATE TABLE IF NOT EXISTS processed_events (
    event_id UUID PRIMARY KEY,
    event_type VARCHAR(128) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE IF NOT EXISTS units (
    id UUID PRIMARY KEY,
    code VARCHAR(32) NOT NULL UNIQUE,
    name_en VARCHAR(120) NOT NULL,
    name_km VARCHAR(120) NOT NULL,
    base_unit_code VARCHAR(32),
    conversion_to_base NUMERIC(19, 6) NOT NULL DEFAULT 1.000000,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS product_types (
    id UUID PRIMARY KEY,
    code VARCHAR(32) NOT NULL UNIQUE,
    name_en VARCHAR(120) NOT NULL,
    name_km VARCHAR(120) NOT NULL,
    description VARCHAR(500),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS payment_methods (
    id UUID PRIMARY KEY,
    code VARCHAR(32) NOT NULL UNIQUE,
    name_en VARCHAR(120) NOT NULL,
    name_km VARCHAR(120) NOT NULL,
    requires_reference BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS currencies (
    id UUID PRIMARY KEY,
    code VARCHAR(3) NOT NULL UNIQUE,
    name_en VARCHAR(120) NOT NULL,
    name_km VARCHAR(120) NOT NULL,
    symbol VARCHAR(10) NOT NULL,
    decimals INT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS statuses (
    id UUID PRIMARY KEY,
    domain VARCHAR(64) NOT NULL,
    code VARCHAR(64) NOT NULL,
    name_en VARCHAR(120) NOT NULL,
    name_km VARCHAR(120) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_statuses_domain_code UNIQUE (domain, code)
);

CREATE INDEX IF NOT EXISTS idx_statuses_domain ON statuses (domain, sort_order);

CREATE TABLE IF NOT EXISTS exchange_rates (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    from_currency VARCHAR(3) NOT NULL,
    to_currency VARCHAR(3) NOT NULL,
    rate NUMERIC(19, 6) NOT NULL,
    effective_date DATE NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_exchange_rates_business_pair_date UNIQUE (business_id, from_currency, to_currency, effective_date)
);

CREATE INDEX IF NOT EXISTS idx_exchange_rates_lookup ON exchange_rates (business_id, from_currency, to_currency, effective_date DESC);

-- Seed Cambodia default currencies
INSERT INTO currencies (id, code, name_en, name_km, symbol, decimals, active, created_at, updated_at, created_by, updated_by, version)
VALUES
    ('10000000-0000-0000-0000-000000000001', 'USD', 'US Dollar', 'ដុល្លារអាមេរិក', '$', 2, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000002', 'KHR', 'Cambodian Riel', 'រៀលខ្មែរ', '៛', 0, TRUE, NOW(), NOW(), 'system', 'system', 0)
ON CONFLICT (code) DO NOTHING;

-- Seed Cambodia default units
INSERT INTO units (id, code, name_en, name_km, base_unit_code, conversion_to_base, active, created_at, updated_at, created_by, updated_by, version)
VALUES
    ('20000000-0000-0000-0000-000000000001', 'PCS', 'Piece', 'ឯកតា', NULL, 1.000000, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('20000000-0000-0000-0000-000000000002', 'BOX', 'Box', 'ប្រអប់', 'PCS', 12.000000, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('20000000-0000-0000-0000-000000000003', 'CASE', 'Case', 'កេស', 'PCS', 24.000000, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('20000000-0000-0000-0000-000000000004', 'KG', 'Kilogram', 'គីឡូក្រាម', NULL, 1.000000, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('20000000-0000-0000-0000-000000000005', 'G', 'Gram', 'ក្រាម', 'KG', 0.001000, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('20000000-0000-0000-0000-000000000006', 'L', 'Liter', 'លីត្រ', NULL, 1.000000, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('20000000-0000-0000-0000-000000000007', 'ML', 'Milliliter', 'មីលីលីត្រ', 'L', 0.001000, TRUE, NOW(), NOW(), 'system', 'system', 0)
ON CONFLICT (code) DO NOTHING;

-- Seed default product types
INSERT INTO product_types (id, code, name_en, name_km, description, active, created_at, updated_at, created_by, updated_by, version)
VALUES
    ('30000000-0000-0000-0000-000000000001', 'PHYSICAL', 'Physical Goods', 'ទំនិញរូបវន្ត', 'Stock-tracked physical inventory item', TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('30000000-0000-0000-0000-000000000002', 'SERVICE', 'Service', 'សេវាកម្ម', 'Non-stock service item', TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('30000000-0000-0000-0000-000000000003', 'COMBO', 'Bundle / Combo', 'ឈុតទំនិញ', 'Bundled product package', TRUE, NOW(), NOW(), 'system', 'system', 0)
ON CONFLICT (code) DO NOTHING;

-- Seed Cambodia default payment methods
INSERT INTO payment_methods (id, code, name_en, name_km, requires_reference, active, created_at, updated_at, created_by, updated_by, version)
VALUES
    ('40000000-0000-0000-0000-000000000001', 'CASH', 'Cash', 'សាច់ប្រាក់', FALSE, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('40000000-0000-0000-0000-000000000002', 'KHQR', 'KHQR', 'ខេអេចឃ្យូអរ (KHQR)', TRUE, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('40000000-0000-0000-0000-000000000003', 'BANK_TRANSFER', 'Bank Transfer', 'ផ្ទេរប្រាក់តាមធនាគារ', TRUE, TRUE, NOW(), NOW(), 'system', 'system', 0)
ON CONFLICT (code) DO NOTHING;

-- Seed default domain statuses
INSERT INTO statuses (id, domain, code, name_en, name_km, sort_order, active, created_at, updated_at, created_by, updated_by, version)
VALUES
    ('50000000-0000-0000-0000-000000000001', 'SALE_ORDER', 'DRAFT', 'Draft', 'ព្រាង', 1, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('50000000-0000-0000-0000-000000000002', 'SALE_ORDER', 'PENDING_PAYMENT', 'Pending Payment', 'រង់ចាំការទូទាត់', 2, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('50000000-0000-0000-0000-000000000003', 'SALE_ORDER', 'COMPLETED', 'Completed', 'បានបញ្ចប់', 3, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('50000000-0000-0000-0000-000000000004', 'SALE_ORDER', 'CANCELLED', 'Cancelled', 'បានបោះបង់', 4, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('50000000-0000-0000-0000-000000000005', 'PURCHASE_ORDER', 'DRAFT', 'Draft', 'ព្រាង', 1, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('50000000-0000-0000-0000-000000000006', 'PURCHASE_ORDER', 'APPROVED', 'Approved', 'បានអនុម័ត', 2, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('50000000-0000-0000-0000-000000000007', 'PURCHASE_ORDER', 'PARTIALLY_RECEIVED', 'Partially Received', 'បានទទួលខ្លះ', 3, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('50000000-0000-0000-0000-000000000008', 'PURCHASE_ORDER', 'RECEIVED', 'Received', 'បានទទួលគ្រប់', 4, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('50000000-0000-0000-0000-000000000009', 'PURCHASE_ORDER', 'CANCELLED', 'Cancelled', 'បានបោះបង់', 5, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('50000000-0000-0000-0000-000000000010', 'PAYMENT', 'PENDING', 'Pending', 'កំពុងរង់ចាំ', 1, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('50000000-0000-0000-0000-000000000011', 'PAYMENT', 'COMPLETED', 'Completed', 'បានទូទាត់', 2, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('50000000-0000-0000-0000-000000000012', 'PAYMENT', 'FAILED', 'Failed', 'បរាជ័យ', 3, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('50000000-0000-0000-0000-000000000013', 'PAYMENT', 'REFUNDED', 'Refunded', 'បានសងប្រាក់វិញ', 4, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('50000000-0000-0000-0000-000000000014', 'BUSINESS', 'TRIAL', 'Trial', 'សាកល្បង', 1, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('50000000-0000-0000-0000-000000000015', 'BUSINESS', 'ACTIVE', 'Active', 'សកម្ម', 2, TRUE, NOW(), NOW(), 'system', 'system', 0),
    ('50000000-0000-0000-0000-000000000016', 'BUSINESS', 'SUSPENDED', 'Suspended', 'ផ្អាក', 3, TRUE, NOW(), NOW(), 'system', 'system', 0)
ON CONFLICT (domain, code) DO NOTHING;
