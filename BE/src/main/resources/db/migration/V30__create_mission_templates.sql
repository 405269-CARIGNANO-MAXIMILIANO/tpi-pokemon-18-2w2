CREATE TABLE mission_templates (
    id             UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    name           VARCHAR(100) NOT NULL,
    description    TEXT         NOT NULL,
    category       VARCHAR(10)  NOT NULL CHECK (category IN ('DAILY', 'WEEKLY')),
    action_type    VARCHAR(50)  NOT NULL,
    target_value   INT          NOT NULL CHECK (target_value > 0),
    credits_reward INT          NOT NULL DEFAULT 0,
    exp_reward     INT          NOT NULL DEFAULT 0,
    is_active      BOOLEAN      NOT NULL DEFAULT TRUE
);
