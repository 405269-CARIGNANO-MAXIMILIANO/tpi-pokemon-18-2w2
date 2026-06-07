package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;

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
    public Set<ActionTypeEnum> getValidActions(GameState state) {
        return Set.of(
                ActionTypeEnum.PLAY_BASIC_POKEMON,
                ActionTypeEnum.EVOLVE_POKEMON,
                ActionTypeEnum.ATTACH_ENERGY,
                ActionTypeEnum.PLAY_ITEM_TRAINER,
                ActionTypeEnum.PLAY_SUPPORTER_TRAINER,
                ActionTypeEnum.PLAY_STADIUM_TRAINER,
                ActionTypeEnum.USE_ABILITY,
                ActionTypeEnum.RETREAT_POKEMON,
                ActionTypeEnum.END_TURN
        );
    }

    @Override
    public TurnPhaseTypeEnum getPhaseType() {
        return TurnPhaseTypeEnum.MAIN;
    }
}
