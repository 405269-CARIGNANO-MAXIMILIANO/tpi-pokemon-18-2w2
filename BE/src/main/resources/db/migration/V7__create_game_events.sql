CREATE TABLE game_events (
    id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    game_id          UUID         NOT NULL REFERENCES games(id) ON DELETE CASCADE,
    sequence_number  INT          NOT NULL,
    event_type       VARCHAR(50)  NOT NULL,
    payload          JSONB        NOT NULL,
    created_at       TIMESTAMP    DEFAULT NOW(),
    UNIQUE (game_id, sequence_number)
);

CREATE INDEX idx_game_events_game_id ON game_events(game_id);
