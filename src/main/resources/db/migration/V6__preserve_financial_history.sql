ALTER TABLE users ADD COLUMN deleted_at TIMESTAMP;

ALTER TABLE portfolios
    ADD COLUMN archived_at TIMESTAMP,
    DROP CONSTRAINT portfolios_user_id_name_key,
    DROP CONSTRAINT portfolios_user_id_fkey,
    ADD CONSTRAINT portfolios_user_id_fkey FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT;

-- An archived portfolio releases its name.
CREATE UNIQUE INDEX uk_portfolios_active_name ON portfolios (user_id, name) WHERE archived_at IS NULL;

ALTER TABLE investments
    DROP CONSTRAINT investments_portfolio_id_fkey,
    ADD CONSTRAINT investments_portfolio_id_fkey FOREIGN KEY (portfolio_id) REFERENCES portfolios (id) ON DELETE RESTRICT;
ALTER TABLE transactions
    DROP CONSTRAINT transactions_portfolio_id_fkey,
    ADD CONSTRAINT transactions_portfolio_id_fkey FOREIGN KEY (portfolio_id) REFERENCES portfolios (id) ON DELETE RESTRICT;
ALTER TABLE portfolio_snapshots
    DROP CONSTRAINT portfolio_snapshots_portfolio_id_fkey,
    ADD CONSTRAINT portfolio_snapshots_portfolio_id_fkey FOREIGN KEY (portfolio_id) REFERENCES portfolios (id) ON DELETE RESTRICT;

-- The audit trail keeps plain ids and outlives what it describes.
ALTER TABLE financial_audit_logs
    DROP CONSTRAINT financial_audit_logs_user_id_fkey,
    DROP CONSTRAINT financial_audit_logs_portfolio_id_fkey;
CREATE INDEX idx_financial_audit_logs_user_created ON financial_audit_logs (user_id, created_at DESC);

CREATE FUNCTION reject_audit_change() RETURNS trigger AS
$$
BEGIN
    RAISE EXCEPTION 'financial_audit_logs is append-only';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER financial_audit_logs_append_only
    BEFORE UPDATE OR DELETE ON financial_audit_logs
    FOR EACH ROW EXECUTE FUNCTION reject_audit_change();
