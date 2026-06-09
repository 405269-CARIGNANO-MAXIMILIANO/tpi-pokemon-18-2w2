package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.engine.MulliganChecker;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;

/**
 * Player draws 1 card from their deck at the start of each turn.
 *
 * The draw is automatic on entry (onEnter). handleAction(DRAW_CARD) is the player's
 * explicit confirmation that the draw phase is complete and they want to advance to
 * MainPhase. The player may play Item Trainer cards between entry and that confirmation.
 *
 * Rules:
 * - First player does not draw on their very first turn (TODO: pending GameState flag).
 * - If the deck is empty when drawing, that player loses (GAME_OVER).
 * - Only ITEM Trainer cards may be played in this phase.
 * - Transitions exclusively to MAIN phase.
 */
public class DrawPhase extends BaseTurnPhase {

    private static final Logger log = LoggerFactory.getLogger(DrawPhase.class);

    private final MulliganChecker mulliganChecker;

    public DrawPhase(MulliganChecker mulliganChecker) {
        this.mulliganChecker = mulliganChecker;
    }

    /**
     * Executes the automatic draw and checks opponent mulligan bonus.
     * Both operations are currently stubbed pending GameState deck API.
     */
    @Override
    public void onEnter(GameState state) {
        super.onEnter(state);
        drawCard(state);
        checkOpponentMulliganBonus(state);
        log.info("Draw phase listo — el jugador puede jugar Items o confirmar con DRAW_CARD para pasar a MAIN");
    }

    /**
     * Handles draw-phase actions.
     * DRAW_CARD transitions to MAIN. PLAY_ITEM_TRAINER resolves the item and stays in phase.
     */
    @Override
    public PhaseResult handleAction(GameState state, PlayerAction action) {
        validateAction(state, action);

        ActionTypeEnum type = action.getActionType();

        if (type == ActionTypeEnum.DRAW_CARD) {
            log.info("Jugador confirma fin de Draw phase — avanzando a MAIN");
            return PhaseResult.successWithTransition(TurnPhaseTypeEnum.MAIN);
        }
        if (type == ActionTypeEnum.PLAY_ITEM_TRAINER) {
            return handlePlayItemTrainer(state);
        }

        return PhaseResult.failure("Acción no válida en Draw phase: " + type);
    }

    @Override
    public Set<ActionTypeEnum> getValidActions(GameState state) {
        return Set.of(ActionTypeEnum.DRAW_CARD, ActionTypeEnum.PLAY_ITEM_TRAINER);
    }

    @Override
    public TurnPhaseTypeEnum getPhaseType() {
        return TurnPhaseTypeEnum.DRAW;
    }

    private void drawCard(GameState state) {
        // TODO: skip draw if GameState.isFirstPlayerFirstTurn() once that flag is available
        // TODO: if GameState.getDeckSize(currentPlayerId) == 0 → signal GAME_OVER
        // TODO: call GameState.drawCard(currentPlayerId) to move 1 card from deck to hand
        log.info("Robo automático de 1 carta (implementación pendiente: GameState no expone deck API)");
    }

    private void checkOpponentMulliganBonus(GameState state) {
        // TODO: retrieve opponent mulligan count from setup context once it is tracked in GameState
        // int bonus = mulliganChecker.opponentBonusCards(opponentMulliganCount).size();
        // if (bonus > 0) → call GameState.drawCard(opponentId) bonus times
        log.debug("Verificación de cartas bonus por mulligan del oponente pendiente — límite de mulligans: {}",
                mulliganChecker.calculateMulliganCount());
    }

    private PhaseResult handlePlayItemTrainer(GameState state) {
        // TODO: validate the played card is SuperType=TRAINER / TrainerType=ITEM once
        // PlayerAction carries a cardId payload; reject Supporter and Stadium types
        // TODO: verify the Item has a "search" or "draw" effect tag before allowing here
        log.info("Item Trainer jugado en Draw phase");
        return PhaseResult.success();
    }
}
