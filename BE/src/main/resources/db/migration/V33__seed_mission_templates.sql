-- =============================================
-- DAILY MISSIONS (15) — 80 credits / 100 EXP
-- =============================================
INSERT INTO mission_templates (name, description, category, action_type, target_value, credits_reward, exp_reward) VALUES
('Personalizador de Avatar',  'Actualiza tu foto de perfil guardando la URL de una nueva imagen.',                           'DAILY', 'UPDATE_AVATAR',           1,  80, 100),
('Apertura del Día',          'Abre tu sobre diario gratuito o compra un sobre en la tienda.',                               'DAILY', 'OPEN_PACK',               1,  80, 100),
('Primer Paso',               'Juega 1 partida en modo multijugador (ganes o pierdas).',                                    'DAILY', 'PLAY_GAME',               1,  80, 100),
('Sabor a Victoria',          'Gana 1 partida multijugador.',                                                                'DAILY', 'WIN_GAME',                1,  80, 100),
('Ingeniero de Mazos',        'Crea o edita un mazo personalizado en el Deck Builder y guárdalo.',                          'DAILY', 'SAVE_DECK',               1,  80, 100),
('Impacto Eléctrico',         'Juega 3 Pokémon de tipo Rayo (Lightning) en total.',                                         'DAILY', 'PLAY_LIGHTNING_POKEMON',  3,  80, 100),
('Llamarada de Gloria',       'Juega 3 Pokémon de tipo Fuego (Fire) en total.',                                             'DAILY', 'PLAY_FIRE_POKEMON',       3,  80, 100),
('Torrente de Agua',          'Juega 3 Pokémon de tipo Agua (Water) en total.',                                             'DAILY', 'PLAY_WATER_POKEMON',      3,  80, 100),
('Primera Sangre',            'Logra el primer Knockout (Fuera de Combate) de cualquier partida.',                          'DAILY', 'FIRST_KNOCKOUT',          1,  80, 100),
('Sobrecarga',                'Une 5 cartas de Energía a tus Pokémon en juego (acumulativo).',                              'DAILY', 'ATTACH_ENERGY',           5,  80, 100),
('Evolución Rápida',          'Evoluciona 2 Pokémon (a Fase 1 o Fase 2) en total.',                                        'DAILY', 'EVOLVE_POKEMON',          2,  80, 100),
('Estratega',                 'Juega 3 cartas de Entrenador de tipo Objeto en una sola partida.',                           'DAILY', 'PLAY_ITEM_TRAINER',       3,  80, 100),
('Trabajo en Equipo',         'Juega 2 cartas de Entrenador de tipo Partidario en total.',                                  'DAILY', 'PLAY_SUPPORTER_TRAINER',  2,  80, 100),
('Banca Llena',               'Coloca 5 Pokémon en tu Banca en una sola partida.',                                         'DAILY', 'FILL_BENCH',              5,  80, 100),
('Golpe Directo',             'Inflige un total de 200 puntos de daño (acumulativo entre partidas).',                       'DAILY', 'DEAL_DAMAGE',             200, 80, 100);

-- =============================================
-- WEEKLY MISSIONS (15) — 200 credits / 250 EXP
-- =============================================
INSERT INTO mission_templates (name, description, category, action_type, target_value, credits_reward, exp_reward) VALUES
('Duelista Veterano',     'Gana 5 partidas multijugador en total.',                                                                   'WEEKLY', 'WIN_GAME',                5,   200, 250),
('Jugador Activo',        'Juega 8 partidas multijugador en total (ganes o pierdas).',                                                'WEEKLY', 'PLAY_GAME',               8,   200, 250),
('Daño Masivo',           'Inflige un total de 1500 puntos de daño acumulado entre partidas.',                                        'WEEKLY', 'DEAL_DAMAGE',             1500, 200, 250),
('Demolición Total',      'Logra 12 Knockouts a Pokémon rivales en total.',                                                           'WEEKLY', 'KNOCKOUT',                12,  200, 250),
('Maestro de Energías',   'Une un total de 25 cartas de Energía.',                                                                    'WEEKLY', 'ATTACH_ENERGY',           25,  200, 250),
('Spam de Entrenadores',  'Juega un total de 20 cartas de Entrenador (cualquier subtipo).',                                           'WEEKLY', 'PLAY_ANY_TRAINER',        20,  200, 250),
('Control del Estadio',   'Juega una carta de Estadio en 3 partidas diferentes.',                                                     'WEEKLY', 'PLAY_STADIUM_IN_GAME',    3,   200, 250),
('Coleccionista',         'Consigue 15 cartas nuevas abriendo sobres de la tienda esta semana.',                                      'WEEKLY', 'COLLECT_CARDS_FROM_PACKS',15,  200, 250),
('Golpe de Gracia',       'Inflige 120 o más puntos de daño con un solo ataque.',                                                     'WEEKLY', 'DEAL_SINGLE_HIT_DAMAGE',  120, 200, 250),
('Dominio EX',            'Juega una carta de Pokémon-EX en 3 partidas distintas.',                                                   'WEEKLY', 'PLAY_EX_POKEMON_IN_GAME', 3,   200, 250),
('Despliegue Fase 2',     'Evoluciona con éxito a un Pokémon de Fase 2 en 2 partidas distintas.',                                     'WEEKLY', 'EVOLVE_PHASE2_IN_GAME',   2,   200, 250),
('Por los Pelos',         'Gana una partida donde a tu Pokémon Activo le queden 20 HP o menos.',                                      'WEEKLY', 'WIN_LOW_HP',              1,   200, 250),
('Variedad de Tipos',     'Juega al menos 1 partida usando un mazo que tenga 2 o más tipos de Pokémon distintos.',                    'WEEKLY', 'WIN_MULTI_TYPE_DECK',     1,   200, 250),
('Victoria Relámpago',    'Gana una partida en menos de 10 turnos totales.',                                                          'WEEKLY', 'WIN_FAST',                1,   200, 250),
('Especialista de Tipo',  'Juega 15 Pokémon del tipo específico seleccionado al azar por la misión.',                                 'WEEKLY', 'PLAY_TYPE_SPECIALIST',    15,  200, 250);
