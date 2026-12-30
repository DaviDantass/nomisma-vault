ALTER TABLE assets
    ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE;

-- Deleting a shared asset must never erase users' financial records.
ALTER TABLE investments
    DROP CONSTRAINT investments_asset_id_fkey,
    ADD CONSTRAINT investments_asset_id_fkey FOREIGN KEY (asset_id) REFERENCES assets (id) ON DELETE RESTRICT;
ALTER TABLE transactions
    DROP CONSTRAINT transactions_asset_id_fkey,
    ADD CONSTRAINT transactions_asset_id_fkey FOREIGN KEY (asset_id) REFERENCES assets (id) ON DELETE RESTRICT;
ALTER TABLE price_alerts
    DROP CONSTRAINT price_alerts_asset_id_fkey,
    ADD CONSTRAINT price_alerts_asset_id_fkey FOREIGN KEY (asset_id) REFERENCES assets (id) ON DELETE RESTRICT;

CREATE INDEX idx_transactions_asset ON transactions (asset_id);
CREATE INDEX idx_alerts_asset_active ON price_alerts (asset_id, is_active);
