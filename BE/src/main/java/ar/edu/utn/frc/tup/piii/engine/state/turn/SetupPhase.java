package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;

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
    public Set<ActionTypeEnum> getValidActions(GameState state) {
        return Set.of(ActionTypeEnum.CHOOSE_ACTIVE_POKEMON, ActionTypeEnum.CHOOSE_BENCH_POKEMON);
    }

    @Override
    public TurnPhaseTypeEnum getPhaseType() {
        return TurnPhaseTypeEnum.SETUP;
    }
}
