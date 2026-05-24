CREATE TABLE players (
    id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    username         VARCHAR(50)  UNIQUE NOT NULL,
    password_hash    VARCHAR      NOT NULL,
    created_at       TIMESTAMP    DEFAULT NOW(),
    first_login      BOOLEAN      DEFAULT TRUE
);
