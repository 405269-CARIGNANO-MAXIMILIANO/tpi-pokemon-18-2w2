CREATE TABLE player_mission_bonuses (
    id          UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    player_id   UUID        NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    category    VARCHAR(10) NOT NULL CHECK (category IN ('DAILY', 'WEEKLY')),
    cycle_start TIMESTAMP   NOT NULL,
    status      VARCHAR(10) NOT NULL DEFAULT 'LOCKED'
                    CHECK (status IN ('LOCKED', 'UNLOCKED', 'CLAIMED')),
    claimed_at  TIMESTAMP,
    UNIQUE (player_id, category, cycle_start)
);

CREATE INDEX idx_player_mission_bonuses_player_id ON player_mission_bonuses(player_id);
