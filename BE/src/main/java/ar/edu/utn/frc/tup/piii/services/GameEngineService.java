package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.response.GameStatusResponseDto;
import ar.edu.utn.frc.tup.piii.engine.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.TurnManager;
import ar.edu.utn.frc.tup.piii.engine.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackPipeline;
import ar.edu.utn.frc.tup.piii.engine.model.ActionResult;
import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.VictoryResult;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.engine.model.card.TrainerCard;
import ar.edu.utn.frc.tup.piii.engine.state.ActiveState;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.SetupState;
import ar.edu.utn.frc.tup.piii.engine.state.WaitingState;
import ar.edu.utn.frc.tup.piii.engine.state.turn.PlayerAction;
import ar.edu.utn.frc.tup.piii.entities.GameEntity;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EventTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.GameStatusEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import ar.edu.utn.frc.tup.piii.repositories.GameRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * PTCG-61 — Game Engine Facade.
 *
 * This is the single entry point for all game logic. Controllers and other services
 * must call this class — never individual engine components directly.
 *
 * Coordinates:
 *   - TurnManager     — phase transitions and action dispatch
 *   - RuleValidator   — pre-action validation
 *   - AttackPipeline  — 7-step attack resolution
 *   - VictoryConditionChecker — win condition evaluation
 *   - EventStoreService       — audit log
 *   - StateSnapshotService    — reconnection recovery
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class GameEngineService {

    private final RuleValidator ruleValidator;
    private final StatusEffectManagerService statusEffectManager;
    private final VictoryConditionChecker victoryConditionChecker;
    private final TurnManager turnManager;
    private final AttackPipeline attackPipeline;
    private final EventStoreService eventStore;
    private final StateSnapshotService snapshotService;
    private final GameRepository gameRepository;
    private final LevelService levelService;

    /** Experience awarded to the human winner when a battle finishes. */
    private static final int WIN_BATTLE_XP = 150;

    /** In-memory registry of active game states (keyed by gameId). */
    private final Map<UUID, GameState> activeGames = new ConcurrentHashMap<>();
    /** Tracks which player is currently taking their turn per game. */
    private final Map<UUID, UUID> currentTurnPlayer = new ConcurrentHashMap<>();

    // ─── PTCG-61 Facade API ─────────────────────────────────────────────────

    /**
     * Creates a new game session, persists the GameEntity, and initialises the
     * in-memory WaitingState. Both players must call startBattle() before setup begins.
     */
    @Transactional
    public UUID createNewGame(UUID player1Id, UUID player2Id) {
        GameEntity entity = GameEntity.builder()
                .player1Id(player1Id)
                .player2Id(player2Id)
                .gameState(GameStatusEnum.WAITING)
                .build();
        GameEntity saved = gameRepository.save(entity);
        UUID gameId = saved.getId();

        activeGames.put(gameId, new WaitingState());

        eventStore.appendEvent(gameId, EventTypeEnum.GAME_CREATED,
                Map.of("player1Id", player1Id, "player2Id", player2Id));

        log.info("Juego {} creado — jugadores: {}, {}", gameId, player1Id, player2Id);
        return gameId;
    }

    /**
     * Transitions the game from WaitingState to SetupState once player game states
     * have been loaded (deck shuffled, initial hand dealt by FieldSetupService).
     */
    public void startSetup(UUID gameId,
                           PlayerGameState player1State,
                           PlayerGameState player2State) {
        requireGame(gameId);
        Map<UUID, PlayerGameState> states = new HashMap<>();
        states.put(player1State.getPlayerId(), player1State);
        states.put(player2State.getPlayerId(), player2State);

        SetupState setupState = new SetupState(gameId, states);
        activeGames.put(gameId, setupState);
        turnManager.initGame(gameId, setupState, TurnPhaseTypeEnum.SETUP);

        updatePersistedState(gameId, GameStatusEnum.SETUP);
        log.info("Juego {} — transición a SETUP", gameId);
    }

    /**
     * Transitions the game from SetupState to ActiveState after both players confirm
     * their initial Pokémon placement and prize cards are set.
     */
    public void activateGame(UUID gameId, UUID firstPlayerId) {
        GameState current = requireGame(gameId);
        if (!(current instanceof SetupState setupState)) {
            throw new IllegalStateException("El juego no está en SETUP: " + gameId);
        }

        ActiveState activeState = new ActiveState(gameId,
                setupState.getAllPlayerStates(), TurnPhaseTypeEnum.DRAW);
        // Keep the in-memory state authoritative for the acting player: the turn phases
        // (DrawPhase/MainPhase/AttackPhase) read the current player from ActiveState.
        activeState.setCurrentTurnPlayerId(firstPlayerId);
        activeState.setTurnNumber(1);
        activeGames.put(gameId, activeState);
        currentTurnPlayer.put(gameId, firstPlayerId);

        turnManager.initGame(gameId, activeState, TurnPhaseTypeEnum.DRAW);
        updatePersistedState(gameId, GameStatusEnum.ACTIVE);
        snapshotService.onPhaseTransition(gameId, activeState, TurnPhaseTypeEnum.DRAW.name());

        log.info("Juego {} — ACTIVO. Primer turno: {}", gameId, firstPlayerId);
    }

    /**
     * Executes a player action through the current turn phase.
     * Validates that it is the player's turn before dispatching.
     */
    public ActionResult executeAction(UUID gameId, UUID playerId, ActionTypeEnum actionType) {
        return executeAction(gameId, playerId, actionType, null, null, null);
    }

    /** Returns the ID of the first Energy card found in the given player's hand, or empty if none. */
    public Optional<String> findFirstEnergyInHand(UUID gameId, UUID playerId) {
        GameState state = activeGames.get(gameId);
        if (!(state instanceof ActiveState active)) return Optional.empty();
        return active.getPlayerState(playerId).getHand().stream()
                .filter(c -> c instanceof EnergyCard)
                .map(Card::getId)
                .findFirst();
    }

    /** Returns IDs of all Basic Pokémon in the given player's hand (in order). */
    public java.util.List<String> findBasicPokemonsInHand(UUID gameId, UUID playerId) {
        GameState state = activeGames.get(gameId);
        if (!(state instanceof ActiveState active)) return java.util.List.of();
        return active.getPlayerState(playerId).getHand().stream()
                .filter(c -> c instanceof PokemonCard p && p.getSubtype() == PokemonStage.BASIC)
                .map(Card::getId)
                .toList();
    }

    /**
     * Returns the name of the highest-damage usable attack for the given player's active Pokémon.
     * Falls back to the first attack if none have damage, or null if no attacks exist.
     * Used by the AI to prefer attacks that actually deal damage.
     */
    public String findBestAttackName(UUID gameId, UUID playerId) {
        GameState state = activeGames.get(gameId);
        if (!(state instanceof ActiveState active)) return null;
        PokemonCard attacker = active.getActivePokemon(playerId).orElse(null);
        if (attacker == null || attacker.getAttacks().isEmpty()) return null;
        java.util.List<Attack> usable = attacker.getAttacks().stream()
                .filter(a -> ruleValidator.validateAttack(attacker, a).isValid())
                .toList();
        if (usable.isEmpty()) return null;
        return usable.stream()
                .max(java.util.Comparator.comparingInt(Attack::getBaseDamage))
                .map(Attack::getName)
                .orElse(usable.get(0).getName());
    }

    /** Returns the number of Pokémon currently on the given player's bench. */
    public int getBenchSize(UUID gameId, UUID playerId) {
        GameState state = activeGames.get(gameId);
        if (!(state instanceof ActiveState active)) return 0;
        return active.getPlayerState(playerId).getBench().size();
    }

    /**
     * Returns pairs of (evolutionCardId, targetPokemonId) for every evolution card in hand
     * that has a matching Pokémon in play (active or bench).
     */
    public java.util.List<String[]> findEvolutionPairs(UUID gameId, UUID playerId) {
        GameState state = activeGames.get(gameId);
        if (!(state instanceof ActiveState active)) return java.util.List.of();
        PlayerGameState ps = active.getPlayerState(playerId);

        java.util.List<PokemonCard> inPlay = new java.util.ArrayList<>();
        if (ps.getActivePokemon() != null) inPlay.add(ps.getActivePokemon());
        inPlay.addAll(ps.getBench());

        java.util.List<String[]> pairs = new java.util.ArrayList<>();
        for (Card c : ps.getHand()) {
            if (!(c instanceof PokemonCard evo) || evo.getSubtype() == PokemonStage.BASIC) continue;
            if (evo.getEvolvesFrom() == null) continue;
            for (PokemonCard target : inPlay) {
                if (evo.getEvolvesFrom().equalsIgnoreCase(target.getName())) {
                    pairs.add(new String[]{evo.getId(), target.getId()});
                    break;
                }
            }
        }
        return pairs;
    }

    /**
     * Executes a player action, optionally naming the attack (for USE_ATTACK).
     */
    public ActionResult executeAction(UUID gameId, UUID playerId, ActionTypeEnum actionType, String attackName) {
        return executeAction(gameId, playerId, actionType, attackName, null, null);
    }

    /**
     * Executes a player action, carrying the card/target ids used by Main-phase actions
     * (PLAY_BASIC_POKEMON, ATTACH_ENERGY, EVOLVE_POKEMON, RETREAT_POKEMON, trainers).
     */
    public ActionResult executeAction(UUID gameId, UUID playerId, ActionTypeEnum actionType,
                                      String attackName, String cardId, String targetId) {
        requireGame(gameId);
        validateTurnOwnership(gameId, playerId);

        log.info("Juego {} — jugador {} ejecuta {}", gameId, playerId, actionType);
        PlayerAction action = new PlayerAction(actionType, attackName, cardId, targetId);
        ActionResult result = turnManager.handleAction(gameId, action);

        if (result.isSuccess()) {
            eventStore.appendEvent(gameId, EventTypeEnum.TURN_ENDED,
                    Map.of("playerId", playerId, "action", actionType.name()));

            if (result.hasTransition()
                    && result.getNextPhase() == TurnPhaseTypeEnum.BETWEEN_TURNS) {
                handleBetweenTurns(gameId);
            } else if (result.hasTransition()
                    && result.getNextPhase() == TurnPhaseTypeEnum.GAME_OVER) {
                persistGameOver(gameId);
            }
        }

        return result;
    }

    /**
     * Plays a card from the acting player's hand. Resolves the concrete Main-phase action from the
     * card type (Pokémon → play/evolve, Energy → attach, Trainer → by trainer type), advancing the
     * turn to MAIN first if needed, then mutates the state through the turn phase.
     *
     * @param zone optional hint; {@code "ENERGY"} forces an energy attachment
     */
    public ActionResult playCardFromHand(UUID gameId, UUID playerId,
                                         String cardId, String targetId, String zone) {
        GameState state = requireGame(gameId);
        validateTurnOwnership(gameId, playerId);
        if (!(state instanceof ActiveState active)) {
            return ActionResult.failure("The game is not active");
        }
        PlayerGameState ps = active.getPlayerState(playerId);
        if (ps == null) {
            return ActionResult.failure("Player not found in the game");
        }
        Card card = ps.findInHandById(cardId).orElse(null);
        if (card == null) {
            return ActionResult.failure("Card not found in hand: " + cardId);
        }
        ActionResult mainReached = ensureMainPhase(gameId, playerId);
        if (!mainReached.isSuccess()) {
            return mainReached;
        }
        ActionTypeEnum action = resolvePlayAction(card, zone);
        return executeAction(gameId, playerId, action, null, cardId, targetId);
    }

    /**
     * Retreats the acting player's Active Pokémon, swapping it with the chosen Bench Pokémon.
     */
    public ActionResult retreat(UUID gameId, UUID playerId, String benchPokemonId) {
        validateTurnOwnership(gameId, playerId);
        ActionResult mainReached = ensureMainPhase(gameId, playerId);
        if (!mainReached.isSuccess()) {
            return mainReached;
        }
        return executeAction(gameId, playerId, ActionTypeEnum.RETREAT_POKEMON, null, null, benchPokemonId);
    }

    /**
     * Validates that the acting player's Active Pokémon can use the named attack (it exists,
     * the Pokémon is not Asleep/Paralyzed, and it has enough energy). Returns a failure with a
     * human-readable reason so the caller can surface it instead of silently skipping the attack.
     */
    public ActionResult validateAttack(UUID gameId, UUID playerId, String attackName) {
        GameState state = requireGame(gameId);
        if (!(state instanceof ActiveState active)) {
            return ActionResult.failure("The game is not active");
        }
        PokemonCard attacker = active.getActivePokemon(playerId).orElse(null);
        if (attacker == null) {
            return ActionResult.failure("You don't have an Active Pokémon to attack with");
        }
        Attack attack = attacker.getAttacks().stream()
                .filter(a -> a.getName().equals(attackName))
                .findFirst()
                .orElse(null);
        if (attack == null) {
            return ActionResult.failure("Attack not found: " + attackName);
        }
        ValidationResult result = ruleValidator.validateAttack(attacker, attack);
        return result.isValid()
                ? ActionResult.success()
                : ActionResult.failure(result.getErrorMessage());
    }

    /**
     * Promotes a Bench Pokémon into the empty Active slot after a knockout. Allowed only while the
     * player has no Active Pokémon. When {@code benchPokemonId} is null the first Bench Pokémon is
     * promoted (used by the AI). The player whose Pokémon was KO'd resolves this interactively.
     */
    public ActionResult promoteActive(UUID gameId, UUID playerId, String benchPokemonId) {
        GameState state = requireGame(gameId);
        if (!(state instanceof ActiveState active)) {
            return ActionResult.failure("The game is not active");
        }
        PlayerGameState ps = active.getPlayerState(playerId);
        if (ps == null) {
            return ActionResult.failure("Player not found in the game");
        }
        if (ps.getActivePokemon() != null) {
            return ActionResult.failure("You already have an Active Pokémon");
        }
        if (ps.getBench().isEmpty()) {
            return ActionResult.failure("You have no Bench Pokémon to promote");
        }
        PokemonCard chosen = (benchPokemonId != null && !benchPokemonId.isBlank())
                ? ps.findInPlayById(benchPokemonId).filter(p -> ps.getBench().contains(p)).orElse(null)
                : ps.getBench().get(0);
        if (chosen == null) {
            return ActionResult.failure("Choose a Bench Pokémon to promote");
        }
        if (!ps.promoteFromBench(chosen)) {
            return ActionResult.failure("Could not promote the Pokémon");
        }
        chosen.setEntryTurn(active.getTurnNumber());

        eventStore.appendEvent(gameId, EventTypeEnum.POKEMON_PLAYED,
                Map.of("playerId", playerId, "pokemonId", chosen.getId(),
                        "promotedToActive", true));
        log.info("Juego {} — jugador {} promovió a {} como nuevo Activo",
                gameId, playerId, chosen.getName());
        return ActionResult.success();
    }

    /**
     * SETUP: the player chooses a Basic Pokémon from their hand as their Active. Once every player
     * has an Active confirmed (the AI is auto-placed), the match is activated and the first turn
     * (decided by the coin toss stored on the game) begins.
     */
    public ActionResult chooseActiveAndStart(UUID gameId, UUID playerId, String cardId) {
        GameState state = requireGame(gameId);
        if (!(state instanceof SetupState setup)) {
            return ActionResult.failure("The game is not in setup phase");
        }
        PlayerGameState ps = setup.getPlayerState(playerId);
        if (ps == null) {
            return ActionResult.failure("Player not found in the game");
        }
        if (ps.getActivePokemon() != null) {
            return ActionResult.failure("You already chose your Active Pokémon");
        }
        Card card = ps.findInHandById(cardId).orElse(null);
        if (!(card instanceof PokemonCard pokemon) || pokemon.getSubtype() != PokemonStage.BASIC) {
            return ActionResult.failure("You must choose a Basic Pokémon from your hand");
        }

        ps.setActivePokemon(pokemon);

        // Confirm every player that already has an Active in play (the AI was auto-placed).
        setup.getAllPlayerStates().forEach((id, st) -> {
            if (st.getActivePokemon() != null) {
                setup.confirmActivePokemon(id);
            }
        });

        eventStore.appendEvent(gameId, EventTypeEnum.POKEMON_PLAYED,
                Map.of("playerId", playerId, "pokemonId", pokemon.getId(), "setupActive", true));
        log.info("Juego {} — jugador {} eligió {} como Activo inicial",
                gameId, playerId, pokemon.getName());

        if (setup.bothPlayersConfirmed()) {
            UUID firstPlayer = gameRepository.findById(gameId)
                    .map(GameEntity::getCurrentTurnPlayerId)
                    .orElse(playerId);
            activateGame(gameId, firstPlayer);
        }
        // Look up the opponent's active Pokémon (bot in solo) to include in the broadcast message.
        String opponentActiveName = setup.getAllPlayerStates().entrySet().stream()
                .filter(e -> !e.getKey().equals(playerId))
                .map(e -> e.getValue().getActivePokemon())
                .filter(p -> p != null)
                .map(p -> p.getName())
                .findFirst()
                .orElse(null);

        String msg = opponentActiveName != null
                ? pokemon.getName() + " chosen as Active — battle started (opponent: " + opponentActiveName + ")"
                : pokemon.getName() + " chosen as Active — battle started";
        return ActionResult.success(msg);
    }

    /** Maps a hand card to the Main-phase action that plays it. */
    private ActionTypeEnum resolvePlayAction(Card card, String zone) {
        if ("ENERGY".equalsIgnoreCase(zone) || card instanceof EnergyCard) {
            return ActionTypeEnum.ATTACH_ENERGY;
        }
        if (card instanceof PokemonCard pokemon) {
            return pokemon.getSubtype() == PokemonStage.BASIC
                    ? ActionTypeEnum.PLAY_BASIC_POKEMON
                    : ActionTypeEnum.EVOLVE_POKEMON;
        }
        if (card instanceof TrainerCard trainer) {
            return switch (trainer.getTrainerType()) {
                case SUPPORTER -> ActionTypeEnum.PLAY_SUPPORTER_TRAINER;
                case STADIUM -> ActionTypeEnum.PLAY_STADIUM_TRAINER;
                case TOOL -> ActionTypeEnum.PLAY_TOOL_TRAINER;
                default -> ActionTypeEnum.PLAY_ITEM_TRAINER;
            };
        }
        throw new IllegalArgumentException("Tipo de carta no jugable: " + card.getName());
    }

    /**
     * Advances the turn to MAIN if it is still in DRAW (confirming the draw). Returns a failure
     * if the game is in a phase from which cards cannot be played.
     */
    private ActionResult ensureMainPhase(UUID gameId, UUID playerId) {
        TurnPhaseTypeEnum phase = turnManager.getCurrentPhaseType(gameId);
        if (phase == TurnPhaseTypeEnum.MAIN) {
            return ActionResult.success();
        }
        if (phase == TurnPhaseTypeEnum.DRAW) {
            return executeAction(gameId, playerId, ActionTypeEnum.DRAW_CARD);
        }
        return ActionResult.failure("Cannot play cards in phase " + phase);
    }

    /**
     * Persists the result when a game reaches GAME_OVER (e.g. via an attack KO that takes the
     * last prize): records the winner and marks the game FINISHED so clients see the outcome.
     */
    private void persistGameOver(UUID gameId) {
        UUID winner = resolveWinner(gameId);
        gameRepository.findById(gameId).ifPresent(g -> {
            boolean alreadyFinished = g.getGameState() == GameStatusEnum.FINISHED;
            g.setWinnerId(winner);
            g.setGameState(GameStatusEnum.FINISHED);
            gameRepository.save(g);
            if (!alreadyFinished) {
                awardVictoryExperience(winner);
            }
        });
        log.info("Juego {} finalizado por GAME_OVER — ganador: {}", gameId, winner);
    }

    /**
     * Grants experience to the human winner of a finished battle. No-op for a null winner or the
     * fixed AI opponent (which has no progress row); failures to award are logged, never thrown,
     * so a progress glitch can't break the game-over flow.
     */
    private void awardVictoryExperience(UUID winnerId) {
        if (winnerId == null || GameBootstrapService.AI_OPPONENT_ID.equals(winnerId)) {
            return;
        }
        try {
            boolean leveledUp = levelService.addExperience(winnerId, WIN_BATTLE_XP);
            log.info("Otorgados {} XP al ganador {}{}", WIN_BATTLE_XP, winnerId,
                    leveledUp ? " (¡subió de nivel!)" : "");
        } catch (RuntimeException ex) {
            log.warn("No se pudo otorgar XP al ganador {}: {}", winnerId, ex.getMessage());
        }
    }

    private UUID resolveWinner(UUID gameId) {
        GameState state = activeGames.get(gameId);
        GameEntity entity = gameRepository.findById(gameId).orElse(null);
        if (!(state instanceof ActiveState active) || entity == null) {
            return null;
        }
        UUID p1 = entity.getPlayer1Id();
        UUID p2 = entity.getPlayer2Id();
        PlayerGameState s1 = active.getPlayerState(p1);
        PlayerGameState s2 = active.getPlayerState(p2);
        // A player wins by taking all their prize cards, or when the opponent has no Pokémon left.
        if (s1 != null && s1.getPrizeCards().isEmpty()) return p1;
        if (s2 != null && s2.getPrizeCards().isEmpty()) return p2;
        if (s2 != null && !s2.hasPokemonInPlay()) return p1;
        if (s1 != null && !s1.hasPokemonInPlay()) return p2;
        return null;
    }

    /**
     * Surrender: the acting player abandons the match, handing the win to their opponent. Marks the
     * game ABANDONED, records the opponent as winner (awarding their victory XP), and tears down the
     * in-memory session. Idempotent — a no-op if the game is already over.
     */
    @Transactional
    public void abandonGame(UUID gameId, UUID playerId) {
        GameEntity entity = gameRepository.findById(gameId)
                .orElseThrow(() -> new IllegalArgumentException("Juego no encontrado: " + gameId));

        if (entity.getGameState() == GameStatusEnum.FINISHED
                || entity.getGameState() == GameStatusEnum.ABANDONED) {
            return; // already over
        }
        if (!playerId.equals(entity.getPlayer1Id()) && !playerId.equals(entity.getPlayer2Id())) {
            throw new IllegalStateException("El jugador no pertenece a esta partida");
        }

        UUID winner = playerId.equals(entity.getPlayer1Id())
                ? entity.getPlayer2Id()
                : entity.getPlayer1Id();

        entity.setWinnerId(winner);
        entity.setGameState(GameStatusEnum.ABANDONED);
        gameRepository.save(entity);

        // Tear down the live session so the game stops accepting actions and frees the registry.
        try {
            if (activeGames.containsKey(gameId)) {
                turnManager.transitionTo(gameId, TurnPhaseTypeEnum.GAME_OVER);
            }
        } catch (RuntimeException ex) {
            log.debug("No se pudo transicionar a GAME_OVER al abandonar {}: {}", gameId, ex.getMessage());
        }
        turnManager.removeSession(gameId);
        activeGames.remove(gameId);
        currentTurnPlayer.remove(gameId);

        awardVictoryExperience(winner);

        eventStore.appendEvent(gameId, EventTypeEnum.VICTORY_DECLARED,
                Map.of("winnerId", winner, "reason", "ABANDONED", "abandonedBy", playerId));
        log.info("Juego {} abandonado por {} — ganador: {}", gameId, playerId, winner);
    }

    /**
     * Returns the live in-memory GameState for the given game.
     */
    public GameState getGameState(UUID gameId) {
        return requireGame(gameId);
    }

    /**
     * True when the second player is the fixed AI opponent (solo vs IA); false for a PvP match.
     * Used to decide whether a human action should be followed by the AI driver.
     */
    public boolean isSoloGame(UUID gameId) {
        return gameRepository.findById(gameId)
                .map(g -> GameBootstrapService.AI_OPPONENT_ID.equals(g.getPlayer2Id()))
                .orElse(false);
    }

    /**
     * Returns the set of actions currently valid for the given game.
     */
    public Set<ActionTypeEnum> getValidActions(UUID gameId) {
        requireGame(gameId);
        return turnManager.getCurrentValidActions(gameId);
    }

    /**
     * Returns a DTO summarising the current game status for API responses.
     */
    public GameStatusResponseDto getGameStatus(UUID gameId) {
        requireGame(gameId);
        GameEntity entity = gameRepository.findById(gameId)
                .orElseThrow(() -> new IllegalArgumentException("Juego no encontrado: " + gameId));

        Set<String> validActions = turnManager.getCurrentValidActions(gameId).stream()
                .map(Enum::name)
                .collect(Collectors.toSet());

        List<String> history = turnManager.getPhaseHistory(gameId).stream()
                .map(Enum::name)
                .toList();

        return new GameStatusResponseDto(
                gameId,
                entity.getGameState().name(),
                turnManager.getCurrentPhaseType(gameId).name(),
                currentTurnPlayer.get(gameId),
                entity.getTurnNumber(),
                entity.getWinnerId(),
                validActions,
                history
        );
    }

    /**
     * Evaluates victory conditions after an attack or KO event.
     * If a winner is found, transitions to GAME_OVER and persists the result.
     */
    public Optional<VictoryResult> checkVictory(UUID gameId,
                                                 UUID player1Id, UUID player2Id) {
        GameState state = requireGame(gameId);
        if (!(state instanceof ActiveState active)) return Optional.empty();

        PlayerGameState p1 = active.getPlayerState(player1Id);
        PlayerGameState p2 = active.getPlayerState(player2Id);

        Optional<VictoryResult> result = victoryConditionChecker.check(
                p1.getPoints(), p2.getPoints(),
                !p1.hasPokemonInPlay(), !p2.hasPokemonInPlay(),
                p1.getDeckSize() == 0,
                p1.getPrizeCards(), p2.getPrizeCards(),
                gameId, player1Id, player2Id);

        result.ifPresent(victory -> {
            turnManager.transitionTo(gameId, TurnPhaseTypeEnum.GAME_OVER);
            boolean alreadyFinished = gameRepository.findById(gameId)
                    .map(g -> g.getGameState() == GameStatusEnum.FINISHED)
                    .orElse(false);
            updatePersistedState(gameId, GameStatusEnum.FINISHED);
            gameRepository.findById(gameId).ifPresent(g -> {
                g.setWinnerId(victory.getWinnerId());
                gameRepository.save(g);
            });
            if (!alreadyFinished) {
                awardVictoryExperience(victory.getWinnerId());
            }
            turnManager.removeSession(gameId);
            activeGames.remove(gameId);
            currentTurnPlayer.remove(gameId);
            log.info("Juego {} finalizado — ganador: {}", gameId, victory.getWinnerId());
        });

        return result;
    }

    // ─── Internal helpers ────────────────────────────────────────────────────

    private void handleBetweenTurns(UUID gameId) {
        // Apply status effects (poison, burn, sleep, paralysis) and then advance to next player's draw
        // Status processing is handled by StatusEffectManagerService in a future integration point.
        switchTurn(gameId);
        turnManager.transitionTo(gameId, TurnPhaseTypeEnum.DRAW);
    }

    private void switchTurn(UUID gameId) {
        UUID current = currentTurnPlayer.get(gameId);
        if (current == null) return;

        GameState state = activeGames.get(gameId);
        if (!(state instanceof ActiveState active)) return;

        UUID next = active.getAllPlayerStates().keySet().stream()
                .filter(id -> !id.equals(current))
                .findFirst()
                .orElse(current);

        currentTurnPlayer.put(gameId, next);
        active.setCurrentTurnPlayerId(next);
        active.setTurnNumber(active.getTurnNumber() + 1);
        gameRepository.findById(gameId).ifPresent(g -> {
            g.setCurrentTurnPlayerId(next);
            g.setTurnNumber(g.getTurnNumber() + 1);
            gameRepository.save(g);
        });

        eventStore.appendEvent(gameId, EventTypeEnum.TURN_STARTED,
                Map.of("playerId", next));
        log.info("Juego {} — turno cambiado a {}", gameId, next);
    }

    private void validateTurnOwnership(UUID gameId, UUID playerId) {
        UUID expected = currentTurnPlayer.get(gameId);
        if (expected != null && !expected.equals(playerId)) {
            throw new IllegalStateException(
                    "No es el turno de " + playerId + ". Turno actual: " + expected);
        }
    }

    /**
     * Returns the ID of the player's ongoing game that is actually live in memory,
     * or empty if none. Any DB-persisted "ongoing" games that are no longer in memory
     * (e.g. after a server restart) are marked ABANDONED so they stop blocking the player.
     */
    public Optional<UUID> findLiveActiveGameId(UUID playerId) {
        List<ar.edu.utn.frc.tup.piii.entities.GameEntity> ongoing =
                gameRepository.findOngoingGamesByPlayer(playerId);
        Optional<UUID> live = Optional.empty();
        for (ar.edu.utn.frc.tup.piii.entities.GameEntity g : ongoing) {
            if (activeGames.containsKey(g.getId())) {
                if (live.isEmpty()) live = Optional.of(g.getId());
            } else {
                // Stale DB record — abandon it so the player can start fresh
                g.setGameState(ar.edu.utn.frc.tup.piii.enums.GameStatusEnum.ABANDONED);
                gameRepository.save(g);
                log.info("Auto-abandoned stale game {} for player {} (not in memory)", g.getId(), playerId);
            }
        }
        return live;
    }

    private GameState requireGame(UUID gameId) {
        GameState state = activeGames.get(gameId);
        if (state == null) {
            throw new IllegalArgumentException("Juego no encontrado en sesión activa: " + gameId);
        }
        return state;
    }

    private void updatePersistedState(UUID gameId, GameStatusEnum newState) {
        gameRepository.findById(gameId).ifPresent(g -> {
            g.setGameState(newState);
            gameRepository.save(g);
        });
    }
}
