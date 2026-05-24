CREATE TABLE free_pack_cooldown (
    player_id          UUID       PRIMARY KEY REFERENCES players(id) ON DELETE CASCADE,
    last_free_pack_at  TIMESTAMP  NOT NULL,
    next_free_pack_at  TIMESTAMP  NOT NULL
);
