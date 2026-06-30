package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.engine.MulliganChecker;
import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.state.ActiveState;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DrawPhaseTest {

    @Mock private MulliganChecker mulliganChecker;
    @Mock private PlayerGameState playerState;
    @Mock private PlayerGameState player2State;
    @Mock private Card drawnCard;

    private DrawPhase drawPhase;
    private UUID gameId;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        drawPhase = new DrawPhase(mulliganChecker);
        gameId = UUID.randomUUID();
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        lenient().when(drawnCard.getName()).thenReturn("Pikachu");
        lenient().when(mulliganChecker.calculateMulliganCount()).thenReturn(0);
    }

    private ActiveState createActiveState(int turnNumber) {
        Map<UUID, PlayerGameState> states = new HashMap<>();
        states.put(player1Id, playerState);
        states.put(player2Id, player2State);
        ActiveState state = new ActiveState(gameId, states, TurnPhaseTypeEnum.DRAW);
        state.setTurnNumber(turnNumber);
        state.setCurrentTurnPlayerId(player1Id);
        return state;
    }

    // ── getPhaseType ──────────────────────────────────────────────────────────

    @Test
    void getPhaseType_ShouldReturnDraw() {
        assertEquals(TurnPhaseTypeEnum.DRAW, drawPhase.getPhaseType());
    }

    // ── getValidActions ────────────────────────────────────────────────────────

    @Test
    void getValidActions_ShouldReturnDrawCardAndPlayItem() {
        ActiveState state = createActiveState(2);
        Set<ActionTypeEnum> actions = drawPhase.getValidActions(state);
        assertTrue(actions.contains(ActionTypeEnum.DRAW_CARD));
        assertTrue(actions.contains(ActionTypeEnum.PLAY_ITEM_TRAINER));
    }

    // ── handleAction DRAW_CARD ────────────────────────────────────────────────

    @Test
    void handleAction_DrawCard_ShouldTransitionToMain() {
        ActiveState state = createActiveState(2);
        PlayerAction action = new PlayerAction(ActionTypeEnum.DRAW_CARD);

        PhaseResult result = drawPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        assertEquals(TurnPhaseTypeEnum.MAIN, result.getNextPhase());
    }

    // ── handleAction PLAY_ITEM_TRAINER ────────────────────────────────────────

    @Test
    void handleAction_PlayItemTrainer_ShouldReturnSuccess() {
        ActiveState state = createActiveState(2);
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_ITEM_TRAINER);

        PhaseResult result = drawPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        assertNull(result.getNextPhase()); // stays in phase
    }

    // ── onEnter — turn 1 skips draw ───────────────────────────────────────────

    @Test
    void onEnter_Turn1_ShouldSkipDraw() {
        ActiveState state = createActiveState(1);

        // Should not throw and should not call drawOneCard
        drawPhase.onEnter(state);
        verify(playerState, never()).drawOneCard();
    }

    // ── onEnter — deck empty skips draw ───────────────────────────────────────

    @Test
    void onEnter_EmptyDeck_ShouldNotDraw() {
        ActiveState state = createActiveState(2);
        when(playerState.getDeckSize()).thenReturn(0);

        drawPhase.onEnter(state);

        verify(playerState, never()).drawOneCard();
    }

    // ── onEnter — normal draw ─────────────────────────────────────────────────

    @Test
    void onEnter_NormalTurn_ShouldDrawOneCard() {
        ActiveState state = createActiveState(2);
        when(playerState.getDeckSize()).thenReturn(5);
        when(playerState.getHand()).thenReturn(new java.util.ArrayList<>());
        when(playerState.drawOneCard()).thenReturn(drawnCard);

        drawPhase.onEnter(state);

        verify(playerState).drawOneCard();
    }

    // ── canTransitionTo ────────────────────────────────────────────────────────

    @Test
    void canTransitionTo_NullPhase_ShouldReturnFalse() {
        assertFalse(drawPhase.canTransitionTo(null));
    }

    // ── handleAction — invalid action throws ──────────────────────────────────

    @Test
    void handleAction_InvalidAction_ShouldThrowIllegalArgument() {
        ActiveState state = createActiveState(2);
        PlayerAction action = new PlayerAction(ActionTypeEnum.END_TURN);

        assertThrows(IllegalArgumentException.class,
                () -> drawPhase.handleAction(state, action));
    }

    // ── onEnter — non-ActiveState skips draw ──────────────────────────────────

    @Test
    void onEnter_NonActiveState_SkipsDraw() {
        ar.edu.utn.frc.tup.piii.engine.state.WaitingState waitingState =
                new ar.edu.utn.frc.tup.piii.engine.state.WaitingState();

        // Should not throw
        drawPhase.onEnter(waitingState);
    }

    // ── getValidActions ────────────────────────────────────────────────────────

    @Test
    void getValidActions_ContainsExactlyDrawCardAndPlayItemTrainer() {
        ActiveState state = createActiveState(2);
        Set<ActionTypeEnum> actions = drawPhase.getValidActions(state);
        assertEquals(2, actions.size());
        assertTrue(actions.contains(ActionTypeEnum.DRAW_CARD));
        assertTrue(actions.contains(ActionTypeEnum.PLAY_ITEM_TRAINER));
    }
}
