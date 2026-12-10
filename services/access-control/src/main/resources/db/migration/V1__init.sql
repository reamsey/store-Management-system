CREATE TABLE IF NOT EXISTS processed_events (
    event_id UUID PRIMARY KEY,
    event_type VARCHAR(128) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE IF NOT EXISTS permissions (
    id UUID PRIMARY KEY,
    code VARCHAR(100) NOT NULL UNIQUE,
    resource VARCHAR(64) NOT NULL,
    action VARCHAR(64) NOT NULL,
    description VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS roles (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(255),
    system_role BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_roles_business_code UNIQUE (business_id, code)
);

CREATE INDEX IF NOT EXISTS idx_roles_business_id ON roles (business_id);

CREATE TABLE IF NOT EXISTS role_permissions (
    role_id UUID NOT NULL REFERENCES roles (id) ON DELETE CASCADE,
    permission_id UUID NOT NULL REFERENCES permissions (id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE IF NOT EXISTS staff_role_assignments (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    user_id VARCHAR(128) NOT NULL,
    user_profile_id UUID,
    role_id UUID NOT NULL REFERENCES roles (id) ON DELETE CASCADE,
    branch_id UUID,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_staff_role_assignments_business_user
    ON staff_role_assignments (business_id, user_id);
CREATE INDEX IF NOT EXISTS idx_staff_role_assignments_role_id
    ON staff_role_assignments (role_id);

CREATE TABLE IF NOT EXISTS staff_members (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    user_profile_id UUID,
    keycloak_user_id VARCHAR(128) NOT NULL,
    username VARCHAR(120) NOT NULL,
    name VARCHAR(150) NOT NULL,
    email VARCHAR(200) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_staff_members_business_kc UNIQUE (business_id, keycloak_user_id)
);

CREATE INDEX IF NOT EXISTS idx_staff_members_business_id ON staff_members (business_id);

INSERT INTO permissions (id, code, resource, action, description, created_at, updated_at, created_by, updated_by, version)
VALUES
    ('10000000-0000-0000-0000-000000000001', 'business:read', 'business', 'read', 'View business profile and settings', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000002', 'business:write', 'business', 'write', 'Update business profile and settings', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000003', 'branch:read', 'branch', 'read', 'View store branches', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000004', 'branch:write', 'branch', 'write', 'Create and update store branches', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000005', 'user:read', 'user', 'read', 'View staff profiles', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000006', 'user:write', 'user', 'write', 'Create, update, enable, and disable staff accounts', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000007', 'role:read', 'role', 'read', 'View roles and staff role assignments', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000008', 'role:write', 'role', 'write', 'Create custom roles and manage role assignments', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000009', 'subscription:read', 'subscription', 'read', 'View SaaS plan and subscription status', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000010', 'subscription:write', 'subscription', 'write', 'Manage SaaS plan and billing changes', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000011', 'reference:read', 'reference', 'read', 'Read currencies, units, and exchange rates', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000012', 'reference:write', 'reference', 'write', 'Manage business exchange rates', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000013', 'media:read', 'media', 'read', 'View and download media assets', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000014', 'media:write', 'media', 'write', 'Upload and delete media assets', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000015', 'product:read', 'product', 'read', 'View product catalog, categories, brands, and prices', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000016', 'product:write', 'product', 'write', 'Create, update, and archive products', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000017', 'partner:read', 'partner', 'read', 'View suppliers and customers', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000018', 'partner:write', 'partner', 'write', 'Create and update suppliers and customers', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000019', 'purchase:read', 'purchase', 'read', 'View purchase orders and goods receipts', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000020', 'purchase:write', 'purchase', 'write', 'Create, approve, and receive purchase orders', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000021', 'inventory:read', 'inventory', 'read', 'View stock balances and stock movements', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000022', 'inventory:write', 'inventory', 'write', 'Adjust, transfer, and count warehouse stock', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000023', 'sales:read', 'sales', 'read', 'View sales orders, receipts, and shifts', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000024', 'sales:write', 'sales', 'write', 'Operate POS checkout, shifts, and returns', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000025', 'payment:read', 'payment', 'read', 'View customer and supplier payment records', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000026', 'payment:write', 'payment', 'write', 'Record payments and process refunds', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000027', 'report:read', 'report', 'read', 'View sales, inventory, and financial reports', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0),
    ('10000000-0000-0000-0000-000000000028', 'setting:write', 'setting', 'write', 'Manage business receipt and threshold settings', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system', 0)
ON CONFLICT (code) DO NOTHING;
