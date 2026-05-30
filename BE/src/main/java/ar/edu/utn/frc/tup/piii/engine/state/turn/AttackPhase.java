package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.engine.state.GameState;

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
    public Set<ActionType> getValidActions(GameState state) {
        return Set.of(ActionType.USE_ATTACK, ActionType.SKIP_ATTACK);
    }

    @Override
    public TurnPhaseType getPhaseType() {
        return TurnPhaseType.ATTACK;
    }
}
