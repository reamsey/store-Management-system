CREATE TABLE IF NOT EXISTS processed_events (
    event_id UUID PRIMARY KEY,
    event_type VARCHAR(128) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE IF NOT EXISTS plans (
    id UUID PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(255),
    price NUMERIC(19, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    billing_cycle VARCHAR(32) NOT NULL DEFAULT 'MONTHLY',
    max_branches INT NOT NULL,
    max_products INT NOT NULL,
    max_staff INT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS plan_features (
    id UUID PRIMARY KEY,
    plan_id UUID NOT NULL REFERENCES plans (id) ON DELETE CASCADE,
    feature_code VARCHAR(80) NOT NULL,
    name VARCHAR(120) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_plan_feature_code UNIQUE (plan_id, feature_code)
);

CREATE TABLE IF NOT EXISTS subscriptions (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL UNIQUE,
    plan_id UUID NOT NULL REFERENCES plans (id),
    status VARCHAR(32) NOT NULL,
    current_period_start TIMESTAMPTZ NOT NULL,
    current_period_end TIMESTAMPTZ NOT NULL,
    trial_ends_at TIMESTAMPTZ,
    auto_renew BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_subscriptions_business_id ON subscriptions (business_id);
CREATE INDEX IF NOT EXISTS idx_subscriptions_status_end ON subscriptions (status, current_period_end);

CREATE TABLE IF NOT EXISTS invoices (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    subscription_id UUID NOT NULL REFERENCES subscriptions (id) ON DELETE CASCADE,
    invoice_number VARCHAR(64) NOT NULL UNIQUE,
    amount NUMERIC(19, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    status VARCHAR(32) NOT NULL,
    issued_at TIMESTAMPTZ NOT NULL,
    due_at TIMESTAMPTZ NOT NULL,
    paid_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_invoices_business_id ON invoices (business_id);
CREATE INDEX IF NOT EXISTS idx_invoices_subscription_id ON invoices (subscription_id);

INSERT INTO plans (id, code, name, description, price, currency, billing_cycle, max_branches, max_products, max_staff, active, created_at, updated_at, created_by, updated_by, version)
VALUES
    ('20000000-0000-0000-0000-000000000001', 'STARTER', 'Starter', 'Single-branch retail POS starter plan', 19.00, 'USD', 'MONTHLY', 1, 500, 5, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('20000000-0000-0000-0000-000000000002', 'GROWTH', 'Growth', 'Multi-branch store operations with inventory and reporting', 49.00, 'USD', 'MONTHLY', 5, 5000, 25, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('20000000-0000-0000-0000-000000000003', 'ENTERPRISE', 'Enterprise', 'High-volume multi-store retail chains', 129.00, 'USD', 'MONTHLY', 50, 100000, 250, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0)
ON CONFLICT (code) DO NOTHING;

INSERT INTO plan_features (id, plan_id, feature_code, name, enabled, created_at, updated_at, created_by, updated_by, version)
VALUES
    ('21000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000001', 'POS_CHECKOUT', 'POS Checkout & Receipts', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('21000000-0000-0000-0000-000000000002', '20000000-0000-0000-0000-000000000001', 'MULTI_BRANCH_TRANSFERS', 'Multi-Branch Stock Transfers', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('21000000-0000-0000-0000-000000000003', '20000000-0000-0000-0000-000000000002', 'POS_CHECKOUT', 'POS Checkout & Receipts', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('21000000-0000-0000-0000-000000000004', '20000000-0000-0000-0000-000000000002', 'MULTI_BRANCH_TRANSFERS', 'Multi-Branch Stock Transfers', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('21000000-0000-0000-0000-000000000005', '20000000-0000-0000-0000-000000000003', 'POS_CHECKOUT', 'POS Checkout & Receipts', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('21000000-0000-0000-0000-000000000006', '20000000-0000-0000-0000-000000000003', 'MULTI_BRANCH_TRANSFERS', 'Multi-Branch Stock Transfers', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('21000000-0000-0000-0000-000000000007', '20000000-0000-0000-0000-000000000003', 'CUSTOM_ROLES', 'Custom RBAC Roles', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0)
ON CONFLICT (plan_id, feature_code) DO NOTHING;
