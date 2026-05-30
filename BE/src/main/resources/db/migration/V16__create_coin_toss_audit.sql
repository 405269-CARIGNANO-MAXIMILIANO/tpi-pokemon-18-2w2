CREATE TABLE coin_toss_audit (
    id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    game_id          UUID,
    seed             VARCHAR(100) NOT NULL,
    result           VARCHAR(5)   NOT NULL CHECK (result IN ('HEADS', 'TAILS')),
    sequence_number  INT          NOT NULL,
    created_at       TIMESTAMP    DEFAULT NOW()
);

CREATE INDEX idx_coin_toss_audit_game_id ON coin_toss_audit(game_id);
