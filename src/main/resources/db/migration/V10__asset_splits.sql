CREATE TABLE asset_splits
(
    id             BIGSERIAL PRIMARY KEY,
    asset_id       BIGINT    NOT NULL REFERENCES assets (id) ON DELETE CASCADE,
    effective_date DATE      NOT NULL,
    old_shares     INTEGER   NOT NULL CHECK (old_shares > 0),
    new_shares     INTEGER   NOT NULL CHECK (new_shares > 0),
    created_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CHECK (old_shares <> new_shares),
    UNIQUE (asset_id, effective_date)
);
