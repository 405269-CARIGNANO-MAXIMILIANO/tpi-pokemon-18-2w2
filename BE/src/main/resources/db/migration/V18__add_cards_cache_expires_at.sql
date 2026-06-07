ALTER TABLE cards_cache
    ADD COLUMN expires_at TIMESTAMP NOT NULL DEFAULT NOW() + INTERVAL '24 hours';

CREATE INDEX IF NOT EXISTS idx_cards_cache_expires_at ON cards_cache (expires_at);
CREATE INDEX IF NOT EXISTS idx_cards_cache_etag       ON cards_cache (etag);
