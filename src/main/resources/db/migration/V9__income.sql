CREATE TABLE incomes
(
    id           BIGSERIAL PRIMARY KEY,
    portfolio_id BIGINT         NOT NULL REFERENCES portfolios (id) ON DELETE RESTRICT,
    asset_id     BIGINT         NOT NULL REFERENCES assets (id) ON DELETE RESTRICT,
    type         VARCHAR(20)    NOT NULL,
    gross_amount DECIMAL(20, 2) NOT NULL CHECK (gross_amount > 0),
    tax_withheld DECIMAL(20, 2) NOT NULL CHECK (tax_withheld >= 0 AND tax_withheld <= gross_amount),
    payment_date DATE           NOT NULL,
    created_at   TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_incomes_portfolio_date ON incomes (portfolio_id, payment_date);
CREATE INDEX idx_incomes_asset ON incomes (asset_id);
