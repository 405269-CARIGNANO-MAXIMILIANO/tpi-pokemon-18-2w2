package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;

/**
 * Abstract base for all turn phases.
 *
 * Provides:
 * - Standard transition logging in onEnter/onExit
 * - Default canTransitionTo using the TurnPhaseTypeEnum transition table
 * - Common validateState/validateAction helpers
 */
public abstract class BaseTurnPhase implements TurnPhase {

    private static final Logger log = LoggerFactory.getLogger(BaseTurnPhase.class);

    @Override
    public void onEnter(GameState state) {
        validateState(state);
        log.info("Entering phase: {}", getPhaseType());
    }

    @Override
    public void onExit(GameState state) {
        validateState(state);
        log.info("Exiting phase: {}", getPhaseType());
    }

    @Override
    public boolean canTransitionTo(TurnPhase nextPhase) {
        if (nextPhase == null) {
            log.warn("Attempted transition from {} to null phase", getPhaseType());
            return false;
        }
        boolean allowed = getPhaseType().canTransitionTo(nextPhase.getPhaseType());
        log.debug("Transition {} -> {}: {}", getPhaseType(), nextPhase.getPhaseType(),
                allowed ? "allowed" : "denied");
        return allowed;
    }

    @Override
    public abstract PhaseResult handleAction(GameState state, PlayerAction action);

    @Override
    public abstract Set<ActionTypeEnum> getValidActions(GameState state);

    @Override
    public abstract TurnPhaseTypeEnum getPhaseType();

    protected void validateState(GameState state) {
        if (state == null) {
            throw new IllegalArgumentException("GameState cannot be null");
        }
    }

    protected void validateAction(GameState state, PlayerAction action) {
        validateState(state);
        if (action == null) {
            throw new IllegalArgumentException("PlayerAction cannot be null");
        }
        if (!getValidActions(state).contains(action.getActionType())) {
            throw new IllegalArgumentException(
                    "Action " + action.getActionType() + " is not valid in phase " + getPhaseType());
        }
    }
}
