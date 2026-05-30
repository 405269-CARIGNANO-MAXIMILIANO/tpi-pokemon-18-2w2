package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.engine.state.GameState;

import java.util.Set;

/**
 * Player draws 1 card from their deck.
 * The first player does not draw on their very first turn.
 * If the deck is empty when drawing, that player loses → GAME_OVER.
 * Transitions to MainPhase on success.
 */
public class DrawPhase extends BaseTurnPhase {

    @Override
    public PhaseResult handleAction(GameState state, PlayerAction action) {
        // TODO: implement
        return null;
    }

    @Override
    public Set<ActionType> getValidActions(GameState state) {
        return Set.of(ActionType.DRAW_CARD);
    }

    @Override
    public TurnPhaseType getPhaseType() {
        return TurnPhaseType.DRAW;
    }
}
