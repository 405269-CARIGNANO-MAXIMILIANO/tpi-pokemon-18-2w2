package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.engine.TurnManager;
import ar.edu.utn.frc.tup.piii.engine.model.ActionResult;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.turn.PlayerAction;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EventTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Application-layer service for turn phase management.
 *
 * Delegates to TurnManager (engine/TurnManager.java) and records phase-change
 * events in the EventStore for audit and reconnection recovery.
 *
 * Turn phase cycle (RF-01b):
 *   SETUP → DRAW → MAIN → ATTACK → BETWEEN_TURNS → DRAW (next player) …
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TurnManagerService {

    private final TurnManager turnManager;
    private final EventStoreService eventStore;

    /**
     * Initialises a new turn session for the game, entering the SETUP phase.
     */
    public void startGame(UUID gameId, GameState gameState) {
        turnManager.initGame(gameId, gameState, TurnPhaseTypeEnum.SETUP);
        eventStore.appendEvent(gameId, EventTypeEnum.PHASE_CHANGED,
                new PhaseChangePayload(null, TurnPhaseTypeEnum.SETUP));
        log.info("Game {} — turn session started in SETUP phase", gameId);
    }

    /**
     * Handles a player action, delegating to the current phase and recording events.
     */
    public ActionResult handleAction(UUID gameId, UUID playerId, ActionTypeEnum actionType) {
        log.info("Game {} — player {} executing action {}", gameId, playerId, actionType);
        PlayerAction action = new PlayerAction(actionType);

        TurnPhaseTypeEnum phaseBefore = turnManager.getCurrentPhaseType(gameId);
        ActionResult result = turnManager.handleAction(gameId, action);

        if (result.isSuccess()) {
            eventStore.appendEvent(gameId, EventTypeEnum.TURN_ENDED,
                    new ActionPayload(playerId, actionType));
            if (result.hasTransition()) {
                eventStore.appendEvent(gameId, EventTypeEnum.PHASE_CHANGED,
                        new PhaseChangePayload(phaseBefore, result.getNextPhase()));
                log.info("Game {} — phase transition {} → {}", gameId, phaseBefore, result.getNextPhase());
            }
        } else {
            log.warn("Game {} — action {} rejected: {}", gameId, actionType, result.getMessage());
        }

        return result;
    }

    /**
     * Forces a phase transition (e.g. when an external condition triggers game over).
     */
    public boolean forceTransition(UUID gameId, TurnPhaseTypeEnum targetPhase) {
        TurnPhaseTypeEnum current = turnManager.getCurrentPhaseType(gameId);
        boolean success = turnManager.transitionTo(gameId, targetPhase);
        if (success) {
            eventStore.appendEvent(gameId, EventTypeEnum.PHASE_CHANGED,
                    new PhaseChangePayload(current, targetPhase));
        }
        return success;
    }

    public Set<ActionTypeEnum> getValidActions(UUID gameId) {
        return turnManager.getCurrentValidActions(gameId);
    }

    public TurnPhaseTypeEnum getCurrentPhase(UUID gameId) {
        return turnManager.getCurrentPhaseType(gameId);
    }

    public List<TurnPhaseTypeEnum> getPhaseHistory(UUID gameId) {
        return turnManager.getPhaseHistory(gameId);
    }

    public GameState getGameState(UUID gameId) {
        return turnManager.getGameState(gameId);
    }

    public void endSession(UUID gameId) {
        turnManager.removeSession(gameId);
    }

    private record PhaseChangePayload(TurnPhaseTypeEnum from, TurnPhaseTypeEnum to) {}
    private record ActionPayload(UUID playerId, ActionTypeEnum actionType) {}
}
