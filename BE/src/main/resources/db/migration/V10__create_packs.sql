CREATE TABLE packs (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    player_id       UUID         NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    pack_type       VARCHAR(20)  NOT NULL
                        CHECK (pack_type IN ('WELCOME', 'LEVEL_UP', 'FREE', 'PURCHASED')),
    cards_obtained  JSONB        NOT NULL,
    opened_at       TIMESTAMP    DEFAULT NOW()
);

CREATE INDEX idx_packs_player_id ON packs(player_id);
