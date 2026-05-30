package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.engine.state.GameState;

import java.util.Set;

/**
 * Processing between turns:
 * 1. Poisoned — place 1 damage counter
 * 2. Burned — coin flip: tails = 2 damage counters
 * 3. Asleep — coin flip: heads = wake up
 * 4. Paralyzed — auto-cure
 * 5. Check Pokemon Ability effects
 * 6. Check if any Pokemon is knocked out
 *
 * Transitions to DrawPhase of the next player's turn.
 */
public class BetweenTurnsPhase extends BaseTurnPhase {

    @Override
    public PhaseResult handleAction(GameState state, PlayerAction action) {
        return null;
    }

    @Override
    public Set<ActionType> getValidActions(GameState state) {
        return Set.of();
    }

    @Override
    public TurnPhaseType getPhaseType() {
        return TurnPhaseType.BETWEEN_TURNS;
    }
}
