-- Prices and average cost keep 8 decimal places, as quantities already did.
ALTER TABLE assets ALTER COLUMN current_price TYPE DECIMAL(20, 8);
ALTER TABLE investments ALTER COLUMN average_price TYPE DECIMAL(20, 8);
ALTER TABLE price_history ALTER COLUMN price TYPE DECIMAL(20, 8);
ALTER TABLE price_alerts ALTER COLUMN target_price TYPE DECIMAL(20, 8);

-- total_amount is what the buyer paid or the seller received. It can be zero or
-- negative when fees exceed a very small sale.
ALTER TABLE transactions
    ALTER COLUMN price TYPE DECIMAL(20, 8),
    ALTER COLUMN total_amount TYPE DECIMAL(20, 2),
    DROP CONSTRAINT transactions_total_amount_check;

ALTER TABLE portfolio_snapshots
    ALTER COLUMN total_invested TYPE DECIMAL(20, 2),
    ALTER COLUMN current_value TYPE DECIMAL(20, 2),
    ALTER COLUMN profit_loss TYPE DECIMAL(20, 2),
    ALTER COLUMN profit_loss_percent TYPE DECIMAL(20, 4);

-- Sales used to add fees to the amount received instead of subtracting them.
UPDATE transactions
SET total_amount = ROUND(quantity * price - COALESCE(fees, 0), 2)
WHERE type = 'SELL';

CREATE INDEX idx_transactions_portfolio_asset ON transactions (portfolio_id, asset_id, transaction_date, id);
