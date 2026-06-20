package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;

/**
 * Terminal phase — the game has ended.
 * No actions are valid and no transitions are possible from this phase.
 */
public class GameOverPhase extends BaseTurnPhase {

    private static final Logger log = LoggerFactory.getLogger(GameOverPhase.class);

    @Override
    public void onEnter(GameState state) {
        log.info("Game over — partida finalizada");
    }

    @Override
    public void onExit(GameState state) {
        log.warn("Attempted to exit GAME_OVER phase — this should never happen");
    }

    @Override
    public PhaseResult handleAction(GameState state, PlayerAction action) {
        return PhaseResult.failure("No se pueden realizar acciones: la partida ha terminado");
    }

    @Override
    public Set<ActionTypeEnum> getValidActions(GameState state) {
        return Set.of();
    }

    @Override
    public TurnPhaseTypeEnum getPhaseType() {
        return TurnPhaseTypeEnum.GAME_OVER;
    }
}
