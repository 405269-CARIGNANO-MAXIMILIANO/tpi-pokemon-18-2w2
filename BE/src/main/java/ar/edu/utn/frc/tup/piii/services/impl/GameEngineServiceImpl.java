package ar.edu.utn.frc.tup.piii.services.impl;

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
import ar.edu.utn.frc.tup.piii.services.EventStoreService;
import ar.edu.utn.frc.tup.piii.services.GameBootstrapService;
import ar.edu.utn.frc.tup.piii.services.GameEngineService;
import ar.edu.utn.frc.tup.piii.services.LevelService;
import ar.edu.utn.frc.tup.piii.services.StateSnapshotService;
import ar.edu.utn.frc.tup.piii.services.StatusEffectManagerService;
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

@Service
@RequiredArgsConstructor
@Slf4j
public class GameEngineServiceImpl implements GameEngineService {

    private final RuleValidator ruleValidator;
    private final StatusEffectManagerService statusEffectManager;
    private final VictoryConditionChecker victoryConditionChecker;
    private final TurnManager turnManager;
    private final AttackPipeline attackPipeline;
    private final EventStoreService eventStore;
    private final StateSnapshotService snapshotService;
    private final GameRepository gameRepository;
    private final LevelService levelService;

    private static final int WIN_BATTLE_XP = 150;

    private final Map<UUID, GameState> activeGames = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> currentTurnPlayer = new ConcurrentHashMap<>();

    @Override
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

    @Override
    public void startSetup(UUID gameId, PlayerGameState player1State, PlayerGameState player2State) {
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

    @Override
    public void activateGame(UUID gameId, UUID firstPlayerId) {
        GameState current = requireGame(gameId);
        if (!(current instanceof SetupState setupState)) {
            throw new IllegalStateException("El juego no está en SETUP: " + gameId);
        }

        ActiveState activeState = new ActiveState(gameId,
                setupState.getAllPlayerStates(), TurnPhaseTypeEnum.DRAW);
        activeState.setCurrentTurnPlayerId(firstPlayerId);
        activeState.setTurnNumber(1);
        activeGames.put(gameId, activeState);
        currentTurnPlayer.put(gameId, firstPlayerId);

        turnManager.initGame(gameId, activeState, TurnPhaseTypeEnum.DRAW);
        updatePersistedState(gameId, GameStatusEnum.ACTIVE);
        snapshotService.onPhaseTransition(gameId, activeState, TurnPhaseTypeEnum.DRAW.name());

        log.info("Juego {} — ACTIVO. Primer turno: {}", gameId, firstPlayerId);
    }

    @Override
    public ActionResult executeAction(UUID gameId, UUID playerId, ActionTypeEnum actionType) {
        return executeAction(gameId, playerId, actionType, null, null, null);
    }

    @Override
    public ActionResult executeAction(UUID gameId, UUID playerId, ActionTypeEnum actionType, String attackName) {
        return executeAction(gameId, playerId, actionType, attackName, null, null);
    }

    @Override
    public ActionResult executeAction(UUID gameId, UUID playerId, ActionTypeEnum actionType,
                                      String attackName, String cardId, String targetId) {
        requireGame(gameId);
        validateTurnOwnership(gameId, playerId);

        // USE_ATTACK and SKIP_ATTACK are only valid in ATTACK phase.
        // If the player is still in MAIN, transition via END_TURN first.
        if (actionType == ActionTypeEnum.USE_ATTACK || actionType == ActionTypeEnum.SKIP_ATTACK) {
            ActionResult ensure = ensureAttackPhase(gameId, playerId);
            if (!ensure.isSuccess()) return ensure;
        }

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

    @Override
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

    @Override
    public ActionResult retreat(UUID gameId, UUID playerId, String benchPokemonId) {
        validateTurnOwnership(gameId, playerId);
        ActionResult mainReached = ensureMainPhase(gameId, playerId);
        if (!mainReached.isSuccess()) {
            return mainReached;
        }
        return executeAction(gameId, playerId, ActionTypeEnum.RETREAT_POKEMON, null, null, benchPokemonId);
    }

    @Override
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

    @Override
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

    @Override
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

    @Override
    @Transactional
    public void abandonGame(UUID gameId, UUID playerId) {
        GameEntity entity = gameRepository.findById(gameId)
                .orElseThrow(() -> new IllegalArgumentException("Juego no encontrado: " + gameId));

        if (entity.getGameState() == GameStatusEnum.FINISHED
                || entity.getGameState() == GameStatusEnum.ABANDONED) {
            return;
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

    @Override
    public GameState getGameState(UUID gameId) {
        return requireGame(gameId);
    }

    @Override
    public boolean isSoloGame(UUID gameId) {
        return gameRepository.findById(gameId)
                .map(g -> GameBootstrapService.AI_OPPONENT_ID.equals(g.getPlayer2Id()))
                .orElse(false);
    }

    @Override
    public Set<ActionTypeEnum> getValidActions(UUID gameId) {
        requireGame(gameId);
        return turnManager.getCurrentValidActions(gameId);
    }

    @Override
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

    @Override
    public Optional<VictoryResult> checkVictory(UUID gameId, UUID player1Id, UUID player2Id) {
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

    @Override
    public Optional<String> findFirstEnergyInHand(UUID gameId, UUID playerId) {
        GameState state = activeGames.get(gameId);
        if (!(state instanceof ActiveState active)) return Optional.empty();
        return active.getPlayerState(playerId).getHand().stream()
                .filter(c -> c instanceof EnergyCard)
                .map(Card::getId)
                .findFirst();
    }

    @Override
    public List<String> findBasicPokemonsInHand(UUID gameId, UUID playerId) {
        GameState state = activeGames.get(gameId);
        if (!(state instanceof ActiveState active)) return List.of();
        return active.getPlayerState(playerId).getHand().stream()
                .filter(c -> c instanceof PokemonCard p && p.getSubtype() == PokemonStage.BASIC)
                .map(Card::getId)
                .toList();
    }

    @Override
    public String findBestAttackName(UUID gameId, UUID playerId) {
        GameState state = activeGames.get(gameId);
        if (!(state instanceof ActiveState active)) return null;
        PokemonCard attacker = active.getActivePokemon(playerId).orElse(null);
        if (attacker == null || attacker.getAttacks().isEmpty()) return null;
        List<Attack> usable = attacker.getAttacks().stream()
                .filter(a -> ruleValidator.validateAttack(attacker, a).isValid())
                .toList();
        if (usable.isEmpty()) return null;
        return usable.stream()
                .max(java.util.Comparator.comparingInt(Attack::getBaseDamage))
                .map(Attack::getName)
                .orElse(usable.get(0).getName());
    }

    @Override
    public int getBenchSize(UUID gameId, UUID playerId) {
        GameState state = activeGames.get(gameId);
        if (!(state instanceof ActiveState active)) return 0;
        return active.getPlayerState(playerId).getBench().size();
    }

    @Override
    public List<String[]> findEvolutionPairs(UUID gameId, UUID playerId) {
        GameState state = activeGames.get(gameId);
        if (!(state instanceof ActiveState active)) return List.of();
        PlayerGameState ps = active.getPlayerState(playerId);

        List<PokemonCard> inPlay = new java.util.ArrayList<>();
        if (ps.getActivePokemon() != null) inPlay.add(ps.getActivePokemon());
        inPlay.addAll(ps.getBench());

        List<String[]> pairs = new java.util.ArrayList<>();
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

    public Optional<UUID> findLiveActiveGameId(UUID playerId) {
        List<GameEntity> ongoing = gameRepository.findOngoingGamesByPlayer(playerId);
        Optional<UUID> live = Optional.empty();
        for (GameEntity g : ongoing) {
            if (activeGames.containsKey(g.getId())) {
                if (live.isEmpty()) live = Optional.of(g.getId());
            } else {
                g.setGameState(GameStatusEnum.ABANDONED);
                gameRepository.save(g);
                log.info("Auto-abandoned stale game {} for player {} (not in memory)", g.getId(), playerId);
            }
        }
        return live;
    }

    private void handleBetweenTurns(UUID gameId) {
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
        if (s1 != null && s1.getPrizeCards().isEmpty()) return p1;
        if (s2 != null && s2.getPrizeCards().isEmpty()) return p2;
        if (s2 != null && !s2.hasPokemonInPlay()) return p1;
        if (s1 != null && !s1.hasPokemonInPlay()) return p2;
        return null;
    }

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

    private ActionResult ensureAttackPhase(UUID gameId, UUID playerId) {
        TurnPhaseTypeEnum phase = turnManager.getCurrentPhaseType(gameId);
        if (phase == TurnPhaseTypeEnum.ATTACK) {
            return ActionResult.success();
        }
        if (phase == TurnPhaseTypeEnum.MAIN) {
            PlayerAction endTurn = new PlayerAction(ActionTypeEnum.END_TURN, null, null, null);
            ActionResult result = turnManager.handleAction(gameId, endTurn);
            if (result.isSuccess()) {
                eventStore.appendEvent(gameId, EventTypeEnum.TURN_ENDED,
                        Map.of("playerId", playerId, "action", ActionTypeEnum.END_TURN.name()));
            }
            return result;
        }
        return ActionResult.failure("Action " + ActionTypeEnum.USE_ATTACK + " is not valid in phase " + phase);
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
