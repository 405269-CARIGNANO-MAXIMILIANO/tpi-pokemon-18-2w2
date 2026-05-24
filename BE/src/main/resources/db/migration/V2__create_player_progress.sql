CREATE TABLE player_progress (
    player_id               UUID     PRIMARY KEY REFERENCES players(id) ON DELETE CASCADE,
    level                   INT      NOT NULL DEFAULT 1,
    experience              INT      NOT NULL DEFAULT 0,
    experience_to_next_level INT     NOT NULL DEFAULT 100,
    solo_mode_unlocked      BOOLEAN  DEFAULT FALSE,
    versus_mode_unlocked    BOOLEAN  DEFAULT FALSE,
    trade_unlocked          BOOLEAN  DEFAULT FALSE,
    updated_at              TIMESTAMP DEFAULT NOW()
);
