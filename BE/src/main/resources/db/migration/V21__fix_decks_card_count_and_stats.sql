ALTER TABLE decks DROP CONSTRAINT IF EXISTS decks_card_count_check;
ALTER TABLE decks ADD  CONSTRAINT decks_card_count_check CHECK (card_count = 20);

ALTER TABLE decks ADD COLUMN wins   INT NOT NULL DEFAULT 0;
ALTER TABLE decks ADD COLUMN losses INT NOT NULL DEFAULT 0;

-- V21: corrige card_count de 60 a 20 y agrega columnas wins/losses
