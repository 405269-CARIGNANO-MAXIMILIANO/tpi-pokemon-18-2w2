package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.chain.AttackPipeline;
import ar.edu.utn.frc.tup.piii.engine.EnergyValidator;
import ar.edu.utn.frc.tup.piii.engine.model.ActionResult;
import ar.edu.utn.frc.tup.piii.engine.observer.GameEventPublisherInterface;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.turn.AttackPhase;
import ar.edu.utn.frc.tup.piii.engine.state.turn.BetweenTurnsPhase;
import ar.edu.utn.frc.tup.piii.engine.state.turn.DrawPhase;
import ar.edu.utn.frc.tup.piii.engine.state.turn.GameOverPhase;
import ar.edu.utn.frc.tup.piii.engine.state.turn.MainPhase;
import ar.edu.utn.frc.tup.piii.engine.state.turn.PhaseResult;
import ar.edu.utn.frc.tup.piii.engine.state.turn.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.state.turn.SetupPhase;
import ar.edu.utn.frc.tup.piii.engine.state.turn.TurnPhase;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.TrainerEffectRegistry;
import ar.edu.utn.frc.tup.piii.services.CoinTossService;
import ar.edu.utn.frc.tup.piii.services.EventStoreService;
import ar.edu.utn.frc.tup.piii.services.FieldSetupService;
import ar.edu.utn.frc.tup.piii.services.StatusEffectManagerService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * PTCG-56 — Turn phase state machine.
 *
 * Maintains one session per active game (keyed by gameId).
 * Each session tracks the current TurnPhase, the GameState, and a history of all
 * phase transitions for debugging. On any action-handling error the session is
 * rolled back to the snapshot taken before the action started.
 *
 * Valid transitions (encoded in TurnPhaseTypeEnum):
 *   SETUP         → DRAW
 *   DRAW          → MAIN | GAME_OVER
 *   MAIN          → ATTACK | BETWEEN_TURNS
 *   ATTACK        → BETWEEN_TURNS | GAME_OVER
 *   BETWEEN_TURNS → DRAW
 *   GAME_OVER     → (none)
 */
@Component
@Slf4j
public class TurnManager {

    private final MulliganChecker mulliganChecker;
    private final CoinTossService coinTossService;
    private final FieldSetupService fieldSetupService;
    private final RuleValidator ruleValidator;
    private final EnergyValidator energyValidator;
    private final AttackPipeline attackPipeline;
    private final KnockoutProcessor knockoutProcessor;
    private final VictoryConditionChecker victoryConditionChecker;
    private final StatusEffectManagerService statusEffectManager;
    private final EventStoreService eventStore;
    private final GameEventPublisherInterface eventPublisher;
    private final ApplicationEventPublisher missionEventPublisher;
    private final TrainerEffectRegistry trainerEffectRegistry;

    private final Map<UUID, GameTurnSession> sessions = new ConcurrentHashMap<>();

    public TurnManager(MulliganChecker mulliganChecker,
                       CoinTossService coinTossService,
                       FieldSetupService fieldSetupService,
                       RuleValidator ruleValidator,
                       EnergyValidator energyValidator,
                       AttackPipeline attackPipeline,
                       KnockoutProcessor knockoutProcessor,
                       VictoryConditionChecker victoryConditionChecker,
                       StatusEffectManagerService statusEffectManager,
                       EventStoreService eventStore,
                       GameEventPublisherInterface eventPublisher,
                       ApplicationEventPublisher missionEventPublisher,
                       TrainerEffectRegistry trainerEffectRegistry) {
        this.mulliganChecker = mulliganChecker;
        this.coinTossService = coinTossService;
        this.fieldSetupService = fieldSetupService;
        this.ruleValidator = ruleValidator;
        this.energyValidator = energyValidator;
        this.attackPipeline = attackPipeline;
        this.knockoutProcessor = knockoutProcessor;
        this.victoryConditionChecker = victoryConditionChecker;
        this.statusEffectManager = statusEffectManager;
        this.eventStore = eventStore;
        this.eventPublisher = eventPublisher;
        this.missionEventPublisher = missionEventPublisher;
        this.trainerEffectRegistry = trainerEffectRegistry;
    }

    /**
     * Creates a new turn session for the given game and enters the initial phase.
     */
    public void initGame(UUID gameId, GameState gameState, TurnPhaseTypeEnum initialPhase) {
        Map<TurnPhaseTypeEnum, TurnPhase> phaseMap = buildPhaseMap();
        TurnPhase startPhase = phaseMap.get(initialPhase);
        if (startPhase == null) {
            throw new IllegalArgumentException("Unknown initial phase: " + initialPhase);
        }
        GameTurnSession session = new GameTurnSession(gameState, phaseMap, startPhase);
        sessions.put(gameId, session);
        startPhase.onEnter(gameState);
        log.info("Game {} initialized — starting phase: {}", gameId, initialPhase);
    }

    /**
     * Attempts to transition the game to the requested phase.
     *
     * @return true if the transition was performed; false if it is not allowed
     */
    public boolean transitionTo(UUID gameId, TurnPhaseTypeEnum type) {
        GameTurnSession session = requireSession(gameId);
        TurnPhase nextPhase = session.phaseMap.get(type);
        if (nextPhase == null) {
            log.warn("Game {} — unknown phase: {}", gameId, type);
            return false;
        }
        if (!session.currentPhase.canTransitionTo(nextPhase)) {
            log.warn("Game {} — transition {} → {} not allowed",
                    gameId, session.currentPhase.getPhaseType(), type);
            return false;
        }
        session.currentPhase.onExit(session.gameState);
        session.phaseHistory.addLast(session.currentPhase.getPhaseType());
        session.currentPhase = nextPhase;
        nextPhase.onEnter(session.gameState);
        log.info("Game {} — transitioned to {}", gameId, type);
        return true;
    }

    /**
     * Dispatches an action to the current phase and handles any resulting transition.
     * On exception, the session is rolled back to the phase that was active before the call.
     */
    public ActionResult handleAction(UUID gameId, PlayerAction action) {
        GameTurnSession session = requireSession(gameId);
        TurnPhase rollbackPhase = session.currentPhase;

        try {
            PhaseResult result = session.currentPhase.handleAction(session.gameState, action);

            if (!result.isSuccess()) {
                return ActionResult.failure(result.getMessage());
            }

            if (result.hasTransition()) {
                boolean transitioned = transitionTo(gameId, result.getNextPhase());
                if (!transitioned) {
                    return ActionResult.failure(
                            "Transición rechazada: " + session.currentPhase.getPhaseType()
                            + " → " + result.getNextPhase());
                }
                return result.getMessage() != null
                        ? ActionResult.successWithTransition(result.getNextPhase(), result.getMessage(), result.getExtraLogs())
                        : ActionResult.successWithTransition(result.getNextPhase());
            }

            return result.getMessage() != null
                    ? ActionResult.success(result.getMessage())
                    : ActionResult.success();

        } catch (Exception e) {
            log.error("Game {} — error handling action {}: {} — rolling back to {}",
                    gameId, action.getActionType(), e.getMessage(),
                    rollbackPhase.getPhaseType());
            session.currentPhase = rollbackPhase;
            return ActionResult.failure("Error interno: " + e.getMessage());
        }
    }

    /**
     * Returns the set of valid actions for the current phase of the given game.
     */
    public Set<ActionTypeEnum> getCurrentValidActions(UUID gameId) {
        GameTurnSession session = requireSession(gameId);
        return session.currentPhase.getValidActions(session.gameState);
    }

    /**
     * Returns the current phase type for the given game.
     */
    public TurnPhaseTypeEnum getCurrentPhaseType(UUID gameId) {
        return requireSession(gameId).currentPhase.getPhaseType();
    }

    /**
     * Returns an immutable snapshot of the phase history for debugging.
     */
    public List<TurnPhaseTypeEnum> getPhaseHistory(UUID gameId) {
        return List.copyOf(requireSession(gameId).phaseHistory);
    }

    /**
     * Returns the GameState for the given game.
     */
    public GameState getGameState(UUID gameId) {
        return requireSession(gameId).gameState;
    }

    /**
     * Removes the session when a game ends to free memory.
     */
    public void removeSession(UUID gameId) {
        sessions.remove(gameId);
        knockoutProcessor.clearGame(gameId);
        log.info("Game {} — session removed", gameId);
    }

    public boolean hasSession(UUID gameId) {
        return sessions.containsKey(gameId);
    }

    private GameTurnSession requireSession(UUID gameId) {
        GameTurnSession session = sessions.get(gameId);
        if (session == null) {
            throw new IllegalStateException("No active turn session for game: " + gameId);
        }
        return session;
    }

    private Map<TurnPhaseTypeEnum, TurnPhase> buildPhaseMap() {
        Map<TurnPhaseTypeEnum, TurnPhase> map = new EnumMap<>(TurnPhaseTypeEnum.class);
        map.put(TurnPhaseTypeEnum.SETUP, new SetupPhase(mulliganChecker, coinTossService, fieldSetupService));
        map.put(TurnPhaseTypeEnum.DRAW, new DrawPhase(mulliganChecker));
        map.put(TurnPhaseTypeEnum.MAIN, new MainPhase(ruleValidator, eventStore, missionEventPublisher, trainerEffectRegistry));
        map.put(TurnPhaseTypeEnum.ATTACK, new AttackPhase(
                attackPipeline, knockoutProcessor, victoryConditionChecker,
                ruleValidator, energyValidator, eventStore, eventPublisher, missionEventPublisher));
        map.put(TurnPhaseTypeEnum.BETWEEN_TURNS, new BetweenTurnsPhase(
                statusEffectManager, knockoutProcessor, victoryConditionChecker,
                eventStore, eventPublisher));
        map.put(TurnPhaseTypeEnum.GAME_OVER, new GameOverPhase());
        return map;
    }

    private static final class GameTurnSession {
        GameState gameState;
        final Map<TurnPhaseTypeEnum, TurnPhase> phaseMap;
        TurnPhase currentPhase;
        final Deque<TurnPhaseTypeEnum> phaseHistory = new ArrayDeque<>();

        GameTurnSession(GameState gameState,
                        Map<TurnPhaseTypeEnum, TurnPhase> phaseMap,
                        TurnPhase currentPhase) {
            this.gameState = gameState;
            this.phaseMap = phaseMap;
            this.currentPhase = currentPhase;
        }
    }
}
