-- Seeds the fixed AI opponent used for solo battles: a player row (so the
-- games.player2_id FK is satisfied), its progress, and a valid 60-card deck
-- (15 distinct XY1 Basic Pokémon x4) used to bootstrap the AI side of a solo game.

INSERT INTO players (id, username, password_hash, email, credits, elo, first_login)
VALUES ('00000000-0000-0000-0000-000000000001', 'AI_OPPONENT', 'N/A',
        'ai-opponent@local', 0, 0, false)
ON CONFLICT (id) DO NOTHING;

INSERT INTO player_progress (player_id, level, experience, experience_to_next,
                             solo_mode_unlocked, versus_mode_unlocked, trade_unlocked, updated_at)
VALUES ('00000000-0000-0000-0000-000000000001', 1, 0, 100, true, true, false, now())
ON CONFLICT (player_id) DO NOTHING;

INSERT INTO decks (id, player_id, name, cards, card_count, energy_type_count, is_valid)
VALUES (
    '00000000-0000-0000-0000-0000000000d1',
    '00000000-0000-0000-0000-000000000001',
    'AI Starter Deck',
    '["xy1-3","xy1-3","xy1-3","xy1-3","xy1-6","xy1-6","xy1-6","xy1-6","xy1-8","xy1-8","xy1-8","xy1-8","xy1-9","xy1-9","xy1-9","xy1-9","xy1-10","xy1-10","xy1-10","xy1-10","xy1-12","xy1-12","xy1-12","xy1-12","xy1-15","xy1-15","xy1-15","xy1-15","xy1-18","xy1-18","xy1-18","xy1-18","xy1-4","xy1-4","xy1-4","xy1-4","xy1-5","xy1-5","xy1-5","xy1-5","xy1-7","xy1-7","xy1-7","xy1-7","xy1-11","xy1-11","xy1-11","xy1-11","xy1-13","xy1-13","xy1-13","xy1-13","xy1-14","xy1-14","xy1-14","xy1-14","xy1-16","xy1-16","xy1-16","xy1-16"]'::jsonb,
    60, 0, true
)
ON CONFLICT (id) DO NOTHING;
