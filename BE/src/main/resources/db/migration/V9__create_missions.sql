CREATE TABLE missions (
    id             UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    player_id      UUID         NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    mission_type   VARCHAR(50)  NOT NULL,
    description    TEXT         NOT NULL,
    target_value   INT          NOT NULL,
    current_value  INT          NOT NULL DEFAULT 0,
    completed      BOOLEAN      DEFAULT FALSE,
    xp_reward      INT          NOT NULL,
    completed_at   TIMESTAMP
);

CREATE INDEX idx_missions_player_id ON missions(player_id);
