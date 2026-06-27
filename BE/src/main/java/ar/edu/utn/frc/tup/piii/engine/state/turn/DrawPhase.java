package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.engine.MulliganChecker;
import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.state.ActiveState;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;

import java.util.UUID;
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
 * - First player does not draw on their very first turn (turn 1, set by activateGame).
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
        if (!(state instanceof ActiveState active)) {
            log.debug("Draw omitido — el estado no es ActiveState");
            return;
        }
        // Official rule: the player who goes first does NOT draw on their very first turn.
        // activateGame() starts the match at turn 1 with the starting player acting, so turn 1
        // uniquely identifies that first turn (turn 2 is the opponent's first turn, who does draw).
        if (active.getTurnNumber() == 1) {
            log.info("Draw omitido — el jugador que empieza no roba en su primer turno");
            return;
        }
        UUID playerId = active.getCurrentTurnPlayerId();
        PlayerGameState ps = active.getPlayerState(playerId);
        if (ps == null) {
            return;
        }
        // An empty deck at draw time is a loss; victory is resolved by VictoryConditionChecker
        // (currentPlayerDeckEmpty) on the next engine evaluation rather than from onEnter here.
        if (ps.getDeckSize() == 0) {
            log.warn("Jugador {} no tiene cartas para robar — mazo vacío", playerId);
            return;
        }
        Card drawn = ps.drawOneCard();
        log.info("Jugador {} robó 1 carta ({}) — mano: {}",
                playerId, drawn == null ? "?" : drawn.getName(), ps.getHand().size());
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
