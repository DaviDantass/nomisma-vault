-- Tokens issued before the last password change carry an older version and stop working.
ALTER TABLE users ADD COLUMN session_version INTEGER NOT NULL DEFAULT 0;

-- One row per login. Only the hash of the current refresh token is stored: presenting an older
-- one means it was copied, and the whole session is revoked.
CREATE TABLE user_sessions
(
    id              UUID PRIMARY KEY,
    user_id         BIGINT      NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    token_hash      VARCHAR(64) NOT NULL,
    session_version INTEGER     NOT NULL,
    expires_at      TIMESTAMP   NOT NULL,
    revoked_at      TIMESTAMP,
    created_at      TIMESTAMP   NOT NULL
);

CREATE INDEX idx_user_sessions_user ON user_sessions (user_id);
