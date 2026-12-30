-- Failed quotes never change last_update, so ordering by it would retry the same assets forever.
ALTER TABLE assets ADD COLUMN last_quote_attempt_at TIMESTAMP;
