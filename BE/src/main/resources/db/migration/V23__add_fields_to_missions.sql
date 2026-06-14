ALTER TABLE missions ADD COLUMN credits_reward INT NOT NULL DEFAULT 0;
ALTER TABLE missions ADD COLUMN created_at     TIMESTAMP DEFAULT NOW();

-- V23: agrega credits_reward y created_at a missions
