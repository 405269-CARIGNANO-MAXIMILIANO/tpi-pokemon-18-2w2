CREATE TABLE state_snapshots (
    id               UUID       PRIMARY KEY DEFAULT gen_random_uuid(),
    game_id          UUID       NOT NULL REFERENCES games(id) ON DELETE CASCADE,
    sequence_number  INT        NOT NULL,
    state_data       JSONB      NOT NULL,
    created_at       TIMESTAMP  DEFAULT NOW(),
    UNIQUE (game_id, sequence_number)
);

CREATE INDEX idx_state_snapshots_game_id ON state_snapshots(game_id);
