package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;

import java.util.Set;

/**
 * Player attacks with their Active Pokemon.
 * Attack resolution uses the Chain of Responsibility — see engine/chain/.
 * Not available on the first player's very first turn.
 * Attacking ends the turn automatically.
 * Transitions to BetweenTurnsPhase or GAME_OVER if a victory condition is met.
 */
public class AttackPhase extends BaseTurnPhase {

    @Override
    public PhaseResult handleAction(GameState state, PlayerAction action) {
        // TODO: implement
        return null;
    }

    @Override
    public Set<ActionTypeEnum> getValidActions(GameState state) {
        return Set.of(ActionTypeEnum.USE_ATTACK, ActionTypeEnum.SKIP_ATTACK);
    }

    @Override
    public TurnPhaseTypeEnum getPhaseType() {
        return TurnPhaseTypeEnum.ATTACK;
    }
}
