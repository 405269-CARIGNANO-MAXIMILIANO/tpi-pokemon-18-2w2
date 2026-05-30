package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.engine.state.GameState;

import java.util.Set;

/**
 * Board preparation phase: each player places their Active Pokemon and up to 5 Bench Pokemon.
 * Transitions to DrawPhase once setup is complete.
 */
public class SetupPhase extends BaseTurnPhase {

    @Override
    public PhaseResult handleAction(GameState state, PlayerAction action) {
        return null;
    }

    @Override
    public Set<ActionType> getValidActions(GameState state) {
        return Set.of(ActionType.CHOOSE_ACTIVE_POKEMON, ActionType.CHOOSE_BENCH_POKEMON);
    }

    @Override
    public TurnPhaseType getPhaseType() {
        return TurnPhaseType.SETUP;
    }
}
