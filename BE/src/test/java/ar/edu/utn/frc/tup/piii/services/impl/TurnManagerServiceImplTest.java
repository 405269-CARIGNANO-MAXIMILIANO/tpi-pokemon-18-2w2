package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.engine.TurnManager;
import ar.edu.utn.frc.tup.piii.engine.model.ActionResult;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import ar.edu.utn.frc.tup.piii.services.EventStoreService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TurnManagerServiceImplTest {

    @Mock private TurnManager turnManager;
    @Mock private EventStoreService eventStore;
    @Mock private GameState gameState;

    @InjectMocks private TurnManagerServiceImpl service;

    private UUID gameId;
    private UUID playerId;

    @BeforeEach
    void setUp() {
        gameId = UUID.randomUUID();
        playerId = UUID.randomUUID();
    }

    @Test
    void startGame_ShouldInitAndLogSetupPhase() {
        service.startGame(gameId, gameState);
        verify(turnManager).initGame(eq(gameId), eq(gameState), eq(TurnPhaseTypeEnum.SETUP));
        verify(eventStore).appendEvent(eq(gameId), any(), any());
    }

    @Test
    void handleAction_SuccessNoTransition_ShouldAppendTurnEndedOnce() {
        ActionResult success = ActionResult.success();
        when(turnManager.getCurrentPhaseType(gameId)).thenReturn(TurnPhaseTypeEnum.MAIN);
        when(turnManager.handleAction(eq(gameId), any())).thenReturn(success);

        ActionResult result = service.handleAction(gameId, playerId, ActionTypeEnum.END_TURN);

        assertTrue(result.isSuccess());
        verify(eventStore, times(1)).appendEvent(eq(gameId), any(), any());
    }

    @Test
    void handleAction_SuccessWithTransition_ShouldAppendTwoEvents() {
        ActionResult successTransition = ActionResult.successWithTransition(TurnPhaseTypeEnum.ATTACK);
        when(turnManager.getCurrentPhaseType(gameId)).thenReturn(TurnPhaseTypeEnum.MAIN);
        when(turnManager.handleAction(eq(gameId), any())).thenReturn(successTransition);

        service.handleAction(gameId, playerId, ActionTypeEnum.END_TURN);

        verify(eventStore, times(2)).appendEvent(eq(gameId), any(), any());
    }

    @Test
    void handleAction_Failure_ShouldNotAppendEvents() {
        ActionResult failure = ActionResult.failure("Bad action");
        when(turnManager.getCurrentPhaseType(gameId)).thenReturn(TurnPhaseTypeEnum.MAIN);
        when(turnManager.handleAction(eq(gameId), any())).thenReturn(failure);

        ActionResult result = service.handleAction(gameId, playerId, ActionTypeEnum.END_TURN);

        assertFalse(result.isSuccess());
        verify(eventStore, never()).appendEvent(any(), any(), any());
    }

    @Test
    void forceTransition_Success_ShouldAppendPhaseChangedEvent() {
        when(turnManager.getCurrentPhaseType(gameId)).thenReturn(TurnPhaseTypeEnum.MAIN);
        when(turnManager.transitionTo(gameId, TurnPhaseTypeEnum.ATTACK)).thenReturn(true);

        boolean result = service.forceTransition(gameId, TurnPhaseTypeEnum.ATTACK);

        assertTrue(result);
        verify(eventStore).appendEvent(eq(gameId), any(), any());
    }

    @Test
    void forceTransition_Failure_ShouldNotAppendEvent() {
        when(turnManager.getCurrentPhaseType(gameId)).thenReturn(TurnPhaseTypeEnum.MAIN);
        when(turnManager.transitionTo(gameId, TurnPhaseTypeEnum.GAME_OVER)).thenReturn(false);

        boolean result = service.forceTransition(gameId, TurnPhaseTypeEnum.GAME_OVER);

        assertFalse(result);
        verify(eventStore, never()).appendEvent(any(), any(), any());
    }

    @Test
    void getValidActions_ShouldDelegateToTurnManager() {
        Set<ActionTypeEnum> actions = Set.of(ActionTypeEnum.END_TURN);
        when(turnManager.getCurrentValidActions(gameId)).thenReturn(actions);

        Set<ActionTypeEnum> result = service.getValidActions(gameId);

        assertEquals(actions, result);
    }

    @Test
    void getCurrentPhase_ShouldDelegateToTurnManager() {
        when(turnManager.getCurrentPhaseType(gameId)).thenReturn(TurnPhaseTypeEnum.DRAW);
        assertEquals(TurnPhaseTypeEnum.DRAW, service.getCurrentPhase(gameId));
    }

    @Test
    void getPhaseHistory_ShouldDelegateToTurnManager() {
        List<TurnPhaseTypeEnum> history = List.of(TurnPhaseTypeEnum.SETUP, TurnPhaseTypeEnum.DRAW);
        when(turnManager.getPhaseHistory(gameId)).thenReturn(history);
        assertEquals(history, service.getPhaseHistory(gameId));
    }

    @Test
    void getGameState_ShouldDelegateToTurnManager() {
        when(turnManager.getGameState(gameId)).thenReturn(gameState);
        assertEquals(gameState, service.getGameState(gameId));
    }

    @Test
    void endSession_ShouldDelegateToTurnManager() {
        service.endSession(gameId);
        verify(turnManager).removeSession(gameId);
    }
}
