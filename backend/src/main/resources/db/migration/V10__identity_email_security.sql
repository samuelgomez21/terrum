ALTER TABLE users ADD COLUMN IF NOT EXISTS credentials_changed_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE users ADD COLUMN IF NOT EXISTS token_version INTEGER DEFAULT 0 NOT NULL;

UPDATE users SET credentials_changed_at = COALESCE(credentials_changed_at, updated_at, created_at, NOW());
ALTER TABLE users ALTER COLUMN credentials_changed_at SET NOT NULL;

CREATE TABLE IF NOT EXISTS two_factor_challenges (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL UNIQUE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    code_hash VARCHAR(255) NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    max_attempts INTEGER NOT NULL DEFAULT 5,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    consumed_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    last_sent_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    client_ip VARCHAR(80)
);
CREATE INDEX IF NOT EXISTS idx_2fa_public_id ON two_factor_challenges(public_id);
CREATE INDEX IF NOT EXISTS idx_2fa_user_active ON two_factor_challenges(user_id, consumed_at, expires_at);

CREATE TABLE IF NOT EXISTS password_reset_tokens (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash VARCHAR(255) NOT NULL UNIQUE,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    consumed_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    requested_ip VARCHAR(80)
);
CREATE INDEX IF NOT EXISTS idx_password_reset_user ON password_reset_tokens(user_id, consumed_at, expires_at);

CREATE TABLE IF NOT EXISTS user_invitations (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash VARCHAR(255) NOT NULL UNIQUE,
    role VARCHAR(40) NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    consumed_at TIMESTAMP WITH TIME ZONE,
    revoked_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    last_sent_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    invited_by_user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT chk_user_invitations_role CHECK (role IN ('SUPER_ADMIN', 'ADMIN_TERRUM', 'VENDEDOR'))
);
CREATE INDEX IF NOT EXISTS idx_invitations_user ON user_invitations(user_id, consumed_at, expires_at);

CREATE TABLE IF NOT EXISTS identity_audit_events (
    id BIGSERIAL PRIMARY KEY,
    event_type VARCHAR(80) NOT NULL,
    actor_user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    target_user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    actor_email VARCHAR(180),
    target_email VARCHAR(180),
    client_ip VARCHAR(80),
    metadata VARCHAR(600),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_identity_audit_created_at ON identity_audit_events(created_at);
CREATE INDEX IF NOT EXISTS idx_identity_audit_target ON identity_audit_events(target_user_id, created_at);
