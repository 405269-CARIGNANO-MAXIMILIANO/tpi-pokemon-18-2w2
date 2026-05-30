CREATE INDEX IF NOT EXISTS idx_cards_cache_name ON cards_cache ((card_data->>'name'));
