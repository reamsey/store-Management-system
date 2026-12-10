CREATE TABLE IF NOT EXISTS processed_events (
    event_id UUID PRIMARY KEY,
    event_type VARCHAR(128) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE IF NOT EXISTS user_profiles (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    keycloak_user_id VARCHAR(128) NOT NULL UNIQUE,
    username VARCHAR(120) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    phone VARCHAR(32),
    email VARCHAR(200) NOT NULL UNIQUE,
    avatar_media_id UUID,
    platform_admin BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_user_profiles_business_id ON user_profiles (business_id);
CREATE INDEX IF NOT EXISTS idx_user_profiles_business_status ON user_profiles (business_id, status);

CREATE TABLE IF NOT EXISTS branch_assignments (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    user_profile_id UUID NOT NULL REFERENCES user_profiles(id) ON DELETE CASCADE,
    branch_id UUID NOT NULL,
    primary_branch BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_branch_assignments_user_branch UNIQUE (business_id, user_profile_id, branch_id)
);

CREATE INDEX IF NOT EXISTS idx_branch_assignments_user ON branch_assignments (business_id, user_profile_id);
