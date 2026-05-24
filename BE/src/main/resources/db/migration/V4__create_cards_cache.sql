CREATE TABLE cards_cache (
    card_id    VARCHAR(20)  PRIMARY KEY,
    card_data  JSONB        NOT NULL,
    etag       VARCHAR(50),
    cached_at  TIMESTAMP    DEFAULT NOW()
);
