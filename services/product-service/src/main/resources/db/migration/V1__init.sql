CREATE TABLE IF NOT EXISTS processed_events (
    event_id UUID PRIMARY KEY,
    event_type VARCHAR(128) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE IF NOT EXISTS categories (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    name VARCHAR(120) NOT NULL,
    slug VARCHAR(140) NOT NULL,
    description VARCHAR(2000),
    parent_id UUID REFERENCES categories(id),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_categories_business_slug UNIQUE (business_id, slug)
);

CREATE INDEX IF NOT EXISTS idx_categories_business_parent ON categories (business_id, parent_id);

CREATE TABLE IF NOT EXISTS brands (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(2000),
    logo_media_id UUID,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_brands_business_name UNIQUE (business_id, name)
);

CREATE INDEX IF NOT EXISTS idx_brands_business_id ON brands (business_id);

CREATE TABLE IF NOT EXISTS products (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    name VARCHAR(200) NOT NULL,
    description VARCHAR(2000),
    category_id UUID NOT NULL REFERENCES categories(id),
    brand_id UUID REFERENCES brands(id),
    unit_id UUID,
    product_type_id UUID,
    primary_image_media_id UUID,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_products_business_category ON products (business_id, category_id);
CREATE INDEX IF NOT EXISTS idx_products_business_name ON products (business_id, LOWER(name));

CREATE TABLE IF NOT EXISTS product_images (
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    media_id UUID NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    PRIMARY KEY (product_id, sort_order)
);

CREATE TABLE IF NOT EXISTS product_variants (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    sku VARCHAR(100) NOT NULL,
    name VARCHAR(200) NOT NULL,
    option_values VARCHAR(500),
    image_media_id UUID,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_product_variants_business_sku UNIQUE (business_id, sku)
);

CREATE INDEX IF NOT EXISTS idx_product_variants_business_product ON product_variants (business_id, product_id);

CREATE TABLE IF NOT EXISTS barcodes (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    variant_id UUID NOT NULL REFERENCES product_variants(id) ON DELETE CASCADE,
    code VARCHAR(100) NOT NULL,
    format VARCHAR(32) NOT NULL,
    primary_barcode BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_barcodes_business_code UNIQUE (business_id, code)
);

CREATE INDEX IF NOT EXISTS idx_barcodes_business_variant ON barcodes (business_id, variant_id);

CREATE TABLE IF NOT EXISTS prices (
    id UUID PRIMARY KEY,
    business_id VARCHAR(64) NOT NULL,
    variant_id UUID NOT NULL REFERENCES product_variants(id) ON DELETE CASCADE,
    selling_price NUMERIC(19, 4) NOT NULL,
    cost_price NUMERIC(19, 4) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_prices_business_variant_currency UNIQUE (business_id, variant_id, currency)
);

CREATE INDEX IF NOT EXISTS idx_prices_business_variant ON prices (business_id, variant_id);
