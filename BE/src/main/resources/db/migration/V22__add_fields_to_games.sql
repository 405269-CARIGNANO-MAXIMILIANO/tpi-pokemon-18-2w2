ALTER TABLE games ADD COLUMN game_mode        VARCHAR(20) NOT NULL DEFAULT 'CASUAL'
    CONSTRAINT games_game_mode_check CHECK (game_mode IN ('CASUAL', 'RANKED', 'SOLO'));

ALTER TABLE games ADD COLUMN player1_deck_id UUID REFERENCES decks(id);
ALTER TABLE games ADD COLUMN player2_deck_id UUID REFERENCES decks(id);
ALTER TABLE games ADD COLUMN finished_at     TIMESTAMP;

-- V22: agrega game_mode, referencias a mazos usados y finished_at a games
