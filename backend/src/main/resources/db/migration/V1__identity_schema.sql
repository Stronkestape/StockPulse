CREATE TABLE warehouses (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code VARCHAR(32) NOT NULL UNIQUE CHECK (code = UPPER(code)),
    name VARCHAR(120) NOT NULL,
    address VARCHAR(255),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE users (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE CHECK (email = LOWER(email)),
    full_name VARCHAR(120) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    is_global_admin BOOLEAN NOT NULL DEFAULT FALSE,
    permissions_version INT NOT NULL DEFAULT 1 CHECK (permissions_version >= 1),
    primary_warehouse_id BIGINT REFERENCES warehouses(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_users_primary_warehouse_id
    ON users (primary_warehouse_id)
    WHERE primary_warehouse_id IS NOT NULL;

CREATE TABLE user_warehouse_roles (
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    warehouse_id BIGINT NOT NULL REFERENCES warehouses(id) ON DELETE CASCADE,
    role VARCHAR(32) NOT NULL CHECK (role IN ('MANAGER', 'OPERATOR', 'VIEWER')),
    PRIMARY KEY (user_id, warehouse_id)
);

CREATE INDEX idx_user_warehouse_roles_warehouse_id
    ON user_warehouse_roles (warehouse_id);

CREATE TABLE refresh_tokens (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    family_id UUID NOT NULL,
    token_hash VARCHAR(255) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    family_expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ,
    revoked_reason VARCHAR(64),
    replaced_by_id BIGINT REFERENCES refresh_tokens(id) ON DELETE SET NULL,
    user_agent VARCHAR(512),
    ip_address VARCHAR(45),
    last_used_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_refresh_tokens_family_id ON refresh_tokens (family_id);
CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens (user_id);
