package ar.edu.utn.frc.tup.piii.engine.state.turn;

import java.util.Collections;
import java.util.Set;

/**
 * Identifies each phase within a turn and encodes the valid transition table.
 *
 * Valid transitions:
 * SETUP         → DRAW
 * DRAW          → MAIN, GAME_OVER
 * MAIN          → ATTACK, BETWEEN_TURNS
 * ATTACK        → BETWEEN_TURNS, GAME_OVER
 * BETWEEN_TURNS → DRAW
 * GAME_OVER     → (none)
 */
public enum TurnPhaseTypeEnum {

    SETUP,
    DRAW,
    MAIN,
    ATTACK,
    BETWEEN_TURNS,
    GAME_OVER;

    private Set<TurnPhaseType> allowedTransitions;

    static {
        SETUP.allowedTransitions         = Set.of(DRAW);
        DRAW.allowedTransitions          = Set.of(MAIN, GAME_OVER);
        MAIN.allowedTransitions          = Set.of(ATTACK, BETWEEN_TURNS);
        ATTACK.allowedTransitions        = Set.of(BETWEEN_TURNS, GAME_OVER);
        BETWEEN_TURNS.allowedTransitions = Set.of(DRAW);
        GAME_OVER.allowedTransitions     = Collections.emptySet();
    }

    public boolean canTransitionTo(TurnPhaseType next) {
        return allowedTransitions.contains(next);
    }
}
