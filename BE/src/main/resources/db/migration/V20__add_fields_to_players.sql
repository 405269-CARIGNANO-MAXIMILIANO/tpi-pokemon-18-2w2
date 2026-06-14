ALTER TABLE players ADD COLUMN email        VARCHAR UNIQUE;
ALTER TABLE players ADD COLUMN avatar_url   VARCHAR;
ALTER TABLE players ADD COLUMN credits      INT NOT NULL DEFAULT 0;
ALTER TABLE players ADD COLUMN elo          INT NOT NULL DEFAULT 0;
ALTER TABLE players ADD COLUMN updated_at   TIMESTAMP DEFAULT NOW();

-- V20: agrega email, avatar_url, credits, elo y updated_at a players
