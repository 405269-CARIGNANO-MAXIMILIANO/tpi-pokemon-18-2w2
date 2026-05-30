package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.engine.state.GameState;

import java.util.Set;

/**
 * Optional actions phase (any order, all optional):
 * - Place Basic Pokemon on Bench
 * - Evolve Pokemon (with restrictions)
 * - Attach 1 Energy card (once per turn)
 * - Play Trainer cards (Items: unlimited; Supporter: 1 per turn; Stadium: 1 per turn)
 * - Retreat Active Pokemon (once per turn)
 * - Use Pokemon Abilities
 *
 * Transitions to AttackPhase (optional) or directly to BetweenTurnsPhase.
 */
public class MainPhase extends BaseTurnPhase {

    @Override
    public PhaseResult handleAction(GameState state, PlayerAction action) {
        // TODO: implement
        return null;
    }

    @Override
    public Set<ActionType> getValidActions(GameState state) {
        return Set.of(
                ActionType.PLAY_BASIC_POKEMON,
                ActionType.EVOLVE_POKEMON,
                ActionType.ATTACH_ENERGY,
                ActionType.PLAY_ITEM_TRAINER,
                ActionType.PLAY_SUPPORTER_TRAINER,
                ActionType.PLAY_STADIUM_TRAINER,
                ActionType.USE_ABILITY,
                ActionType.RETREAT_POKEMON,
                ActionType.END_TURN
        );
    }

    @Override
    public TurnPhaseType getPhaseType() {
        return TurnPhaseType.MAIN;
    }
}
