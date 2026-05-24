CREATE TABLE trades (
    id                  UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    offerer_id          UUID         NOT NULL REFERENCES players(id),
    receiver_id         UUID         NOT NULL REFERENCES players(id),
    offered_card_id     VARCHAR(20)  NOT NULL,
    requested_card_id   VARCHAR(20)  NOT NULL,
    status              VARCHAR(20)  NOT NULL DEFAULT 'PENDING'
                            CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED', 'CANCELLED')),
    created_at          TIMESTAMP    DEFAULT NOW(),
    resolved_at         TIMESTAMP
);

CREATE INDEX idx_trades_offerer_id   ON trades(offerer_id);
CREATE INDEX idx_trades_receiver_id  ON trades(receiver_id);
CREATE INDEX idx_trades_status       ON trades(status);
