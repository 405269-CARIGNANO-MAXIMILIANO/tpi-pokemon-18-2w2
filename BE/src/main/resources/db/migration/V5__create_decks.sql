CREATE TABLE decks (
    id                  UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    player_id           UUID         NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    name                VARCHAR(50)  NOT NULL,
    cards               JSONB        NOT NULL,
    card_count          INT          NOT NULL CHECK (card_count = 60),
    energy_type_count   INT          NOT NULL CHECK (energy_type_count >= 0 AND energy_type_count <= 3),
    is_valid            BOOLEAN      DEFAULT FALSE,
    created_at          TIMESTAMP    DEFAULT NOW(),
    updated_at          TIMESTAMP    DEFAULT NOW()
);

CREATE OR REPLACE FUNCTION check_max_decks_per_player()
RETURNS TRIGGER AS $$
BEGIN
    IF (SELECT COUNT(*) FROM decks WHERE player_id = NEW.player_id) >= 25 THEN
        RAISE EXCEPTION 'Player cannot have more than 25 decks';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER max_decks_per_player
    BEFORE INSERT ON decks
    FOR EACH ROW
    EXECUTE FUNCTION check_max_decks_per_player();
