CREATE TABLE player_collection (
    id           UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    player_id    UUID         NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    card_id      VARCHAR(20)  NOT NULL,
    quantity     INT          NOT NULL DEFAULT 1 CHECK (quantity >= 1 AND quantity <= 2),
    obtained_at  TIMESTAMP    DEFAULT NOW(),
    UNIQUE (player_id, card_id)
);
