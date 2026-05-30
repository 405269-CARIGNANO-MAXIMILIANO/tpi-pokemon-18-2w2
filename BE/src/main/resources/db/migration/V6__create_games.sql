CREATE TABLE games (
    id                      UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    player1_id              UUID         NOT NULL REFERENCES players(id),
    player2_id              UUID         NOT NULL REFERENCES players(id),
    current_turn_player_id  UUID         REFERENCES players(id),
    turn_number             INT          NOT NULL DEFAULT 1,
    game_state              VARCHAR(20)  NOT NULL DEFAULT 'WAITING'
                                CHECK (game_state IN ('WAITING', 'SETUP', 'ACTIVE', 'FINISHED', 'ABANDONED')),
    player1_points          INT          NOT NULL DEFAULT 0 CHECK (player1_points >= 0 AND player1_points <= 3),
    player2_points          INT          NOT NULL DEFAULT 0 CHECK (player2_points >= 0 AND player2_points <= 3),
    winner_id               UUID         REFERENCES players(id),
    stadium_card_id         VARCHAR(20)  REFERENCES cards_cache(card_id),
    created_at              TIMESTAMP    DEFAULT NOW(),
    updated_at              TIMESTAMP    DEFAULT NOW()
);

CREATE INDEX idx_games_player1_id  ON games(player1_id);
CREATE INDEX idx_games_player2_id  ON games(player2_id);
CREATE INDEX idx_games_game_state  ON games(game_state);
