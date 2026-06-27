CREATE TABLE player_missions (
    id               UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    player_id        UUID        NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    template_id      UUID        NOT NULL REFERENCES mission_templates(id),
    current_progress INT         NOT NULL DEFAULT 0,
    status           VARCHAR(15) NOT NULL DEFAULT 'IN_PROGRESS'
                         CHECK (status IN ('IN_PROGRESS', 'COMPLETED', 'CLAIMED')),
    assigned_at      TIMESTAMP   NOT NULL DEFAULT NOW(),
    cycle_start      TIMESTAMP   NOT NULL,
    claimed_at       TIMESTAMP,
    resolved_param   VARCHAR(50)
);

CREATE INDEX idx_player_missions_player_id ON player_missions(player_id);
CREATE INDEX idx_player_missions_status    ON player_missions(status);
