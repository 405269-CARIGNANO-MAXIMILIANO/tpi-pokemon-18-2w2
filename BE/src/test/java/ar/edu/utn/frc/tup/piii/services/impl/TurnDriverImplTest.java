package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.response.GameStatusResponseDto;
import ar.edu.utn.frc.tup.piii.engine.model.ActionResult;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.services.GameEngineService;
import ar.edu.utn.frc.tup.piii.services.GameStateBroadcaster;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class TurnDriverImplTest {

    @Mock private GameEngineService gameEngineService;
    @Mock private GameStateBroadcaster broadcaster;

    @InjectMocks private TurnDriverImpl turnDriver;

    private UUID gameId;
    private UUID playerId;

    @BeforeEach
    void setUp() {
        gameId = UUID.randomUUID();
        playerId = UUID.randomUUID();
    }

    private GameStatusResponseDto createStatus(String state, UUID turnPlayerId, Set<String> actions) {
        return new GameStatusResponseDto(gameId, state, "MAIN", turnPlayerId, 1, null, actions, null);
    }

    @Test
    void advanceTurn_GameNotActive_ShouldReturn() {
        when(gameEngineService.getGameStatus(gameId))
                .thenReturn(createStatus("FINISHED", playerId, Set.of()));

        turnDriver.advanceTurn(gameId, playerId, false, null);

        verify(gameEngineService, never()).executeAction(any(), any(), any());
    }

    @Test
    void advanceTurn_NotPlayerTurn_ShouldReturn() {
        UUID otherPlayer = UUID.randomUUID();
        when(gameEngineService.getGameStatus(gameId))
                .thenReturn(createStatus("ACTIVE", otherPlayer, Set.of()));

        turnDriver.advanceTurn(gameId, playerId, false, null);

        verify(gameEngineService, never()).executeAction(any(), any(), any());
    }

    @Test
    void advanceTurn_GetStatusThrows_ShouldReturn() {
        when(gameEngineService.getGameStatus(gameId)).thenThrow(new RuntimeException("Game not found"));

        turnDriver.advanceTurn(gameId, playerId, false, null);

        verify(gameEngineService, never()).executeAction(any(), any(), any());
    }

    @Test
    void advanceTurn_DrawCard_ShouldExecuteDrawCard() {
        // First call: DRAW_CARD action available; second call: not player's turn (end loop)
        GameStatusResponseDto drawStatus = createStatus("ACTIVE", playerId, Set.of(ActionTypeEnum.DRAW_CARD.name()));
        GameStatusResponseDto endStatus = createStatus("ACTIVE", UUID.randomUUID(), Set.of());
        when(gameEngineService.getGameStatus(gameId)).thenReturn(drawStatus, endStatus);
        when(gameEngineService.executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.DRAW_CARD)))
                .thenReturn(ActionResult.success());

        turnDriver.advanceTurn(gameId, playerId, false, null);

        verify(gameEngineService).executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.DRAW_CARD));
    }

    @Test
    void advanceTurn_EndTurn_ShouldExecuteEndTurn() {
        GameStatusResponseDto endTurnStatus = createStatus("ACTIVE", playerId, Set.of(ActionTypeEnum.END_TURN.name()));
        GameStatusResponseDto doneStatus = createStatus("ACTIVE", UUID.randomUUID(), Set.of());
        when(gameEngineService.getGameStatus(gameId)).thenReturn(endTurnStatus, doneStatus);
        when(gameEngineService.executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.END_TURN)))
                .thenReturn(ActionResult.success());

        turnDriver.advanceTurn(gameId, playerId, false, null);

        verify(gameEngineService).executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.END_TURN));
    }

    @Test
    void advanceTurn_SkipAttack_ShouldExecuteSkipAttack() {
        GameStatusResponseDto skipStatus = createStatus("ACTIVE", playerId, Set.of(ActionTypeEnum.SKIP_ATTACK.name()));
        GameStatusResponseDto doneStatus = createStatus("ACTIVE", UUID.randomUUID(), Set.of());
        when(gameEngineService.getGameStatus(gameId)).thenReturn(skipStatus, doneStatus);
        when(gameEngineService.executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.SKIP_ATTACK)))
                .thenReturn(ActionResult.success());

        turnDriver.advanceTurn(gameId, playerId, false, null);

        verify(gameEngineService).executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.SKIP_ATTACK));
    }

    @Test
    void advanceTurn_UseAttackWithTryAttack_ShouldExecuteAttack() {
        GameStatusResponseDto attackStatus = createStatus("ACTIVE", playerId, Set.of(ActionTypeEnum.USE_ATTACK.name()));
        GameStatusResponseDto doneStatus = createStatus("ACTIVE", UUID.randomUUID(), Set.of());
        when(gameEngineService.getGameStatus(gameId)).thenReturn(attackStatus, doneStatus);
        when(gameEngineService.executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.USE_ATTACK), eq("Thunderbolt")))
                .thenReturn(ActionResult.success("Attack resolved"));

        turnDriver.advanceTurn(gameId, playerId, true, "Thunderbolt");

        verify(gameEngineService).executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.USE_ATTACK), eq("Thunderbolt"));
    }

    @Test
    void advanceTurn_UseAttackWithoutTryAttack_ShouldSkip() {
        GameStatusResponseDto attackStatus = createStatus("ACTIVE", playerId, Set.of(ActionTypeEnum.USE_ATTACK.name()));
        GameStatusResponseDto doneStatus = createStatus("ACTIVE", UUID.randomUUID(), Set.of());
        when(gameEngineService.getGameStatus(gameId)).thenReturn(attackStatus, doneStatus);
        when(gameEngineService.executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.SKIP_ATTACK)))
                .thenReturn(ActionResult.success());

        turnDriver.advanceTurn(gameId, playerId, false, null);

        verify(gameEngineService).executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.SKIP_ATTACK));
    }

    @Test
    void advanceTurn_NoValidActions_ShouldReturnImmediately() {
        GameStatusResponseDto noActionStatus = createStatus("ACTIVE", playerId, Set.of());
        when(gameEngineService.getGameStatus(gameId)).thenReturn(noActionStatus);

        turnDriver.advanceTurn(gameId, playerId, false, null);

        verify(gameEngineService, never()).executeAction(any(), any(), any());
    }

    @Test
    void advanceTurn_AutoAttachEnergy_EndTurn_ShouldCallHelpers() {
        GameStatusResponseDto endTurnStatus = createStatus("ACTIVE", playerId, Set.of(ActionTypeEnum.END_TURN.name()));
        GameStatusResponseDto doneStatus = createStatus("ACTIVE", UUID.randomUUID(), Set.of());
        when(gameEngineService.getGameStatus(gameId)).thenReturn(endTurnStatus, doneStatus);
        when(gameEngineService.executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.END_TURN)))
                .thenReturn(ActionResult.success());
        when(gameEngineService.findEvolutionPairs(gameId, playerId)).thenReturn(List.of());
        when(gameEngineService.findBasicPokemonsInHand(gameId, playerId)).thenReturn(List.of());
        when(gameEngineService.findFirstEnergyInHand(gameId, playerId)).thenReturn(Optional.empty());

        turnDriver.advanceTurn(gameId, playerId, false, null, true);

        verify(gameEngineService).findEvolutionPairs(gameId, playerId);
        verify(gameEngineService).findBasicPokemonsInHand(gameId, playerId);
        verify(gameEngineService).findFirstEnergyInHand(gameId, playerId);
    }

    @Test
    void advanceTurn_AutoAttachEnergyWithSuccess_ShouldBroadcastAfterAttachAndEvolve() {
        GameStatusResponseDto endTurnStatus = createStatus("ACTIVE", playerId, Set.of(ActionTypeEnum.END_TURN.name()));
        GameStatusResponseDto doneStatus = createStatus("ACTIVE", UUID.randomUUID(), Set.of());
        when(gameEngineService.getGameStatus(gameId)).thenReturn(endTurnStatus, doneStatus);
        when(gameEngineService.executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.END_TURN)))
                .thenReturn(ActionResult.success());

        // evolution pair found and succeeds
        when(gameEngineService.findEvolutionPairs(gameId, playerId))
                .thenReturn(List.<String[]>of(new String[]{"card1", "target1"}));
        when(gameEngineService.executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.EVOLVE_POKEMON),
                isNull(), eq("card1"), eq("target1")))
                .thenReturn(ActionResult.success("Evolved!"));

        when(gameEngineService.findBasicPokemonsInHand(gameId, playerId)).thenReturn(List.of());
        when(gameEngineService.findFirstEnergyInHand(gameId, playerId)).thenReturn(Optional.of("e1"));
        when(gameEngineService.executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.ATTACH_ENERGY),
                isNull(), eq("e1"), isNull()))
                .thenReturn(ActionResult.success("Energy attached"));

        turnDriver.advanceTurn(gameId, playerId, false, null, true);

        verify(broadcaster, atLeastOnce()).broadcastState(any(), any());
    }

    @Test
    void advanceTurn_LoopLimitHit_ShouldStop() {
        GameStatusResponseDto status = createStatus("ACTIVE", playerId, Set.of(ActionTypeEnum.DRAW_CARD.name()));
        // Mock getGameStatus to always return drawStatus so it loops 16 times
        when(gameEngineService.getGameStatus(gameId)).thenReturn(status);
        when(gameEngineService.executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.DRAW_CARD)))
                .thenReturn(ActionResult.success());

        turnDriver.advanceTurn(gameId, playerId, false, null);

        // Verify executeAction was called 16 times (the loop limit)
        verify(gameEngineService, times(16)).executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.DRAW_CARD));
    }

    @Test
    void advanceTurn_AutoAttach_EvolveThrows_ShouldContinue() {
        GameStatusResponseDto endTurnStatus = createStatus("ACTIVE", playerId, Set.of(ActionTypeEnum.END_TURN.name()));
        GameStatusResponseDto doneStatus = createStatus("ACTIVE", UUID.randomUUID(), Set.of());
        when(gameEngineService.getGameStatus(gameId)).thenReturn(endTurnStatus, doneStatus);
        when(gameEngineService.executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.END_TURN)))
                .thenReturn(ActionResult.success());

        when(gameEngineService.findEvolutionPairs(gameId, playerId)).thenThrow(new RuntimeException("DB error"));
        when(gameEngineService.findBasicPokemonsInHand(gameId, playerId)).thenReturn(List.of("cardId"));
        when(gameEngineService.getBenchSize(gameId, playerId)).thenReturn(5); // Bench size >= 5, should break

        turnDriver.advanceTurn(gameId, playerId, false, null, true);

        verify(gameEngineService, never()).executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.EVOLVE_POKEMON), any(), any(), any());
        verify(gameEngineService, never()).executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.PLAY_BASIC_POKEMON), any(), any(), any());
    }

    @Test
    void advanceTurn_AutoAttach_EvolveAndBenchActionsThrow_ShouldContinue() {
        GameStatusResponseDto endTurnStatus = createStatus("ACTIVE", playerId, Set.of(ActionTypeEnum.END_TURN.name()));
        GameStatusResponseDto doneStatus = createStatus("ACTIVE", UUID.randomUUID(), Set.of());
        when(gameEngineService.getGameStatus(gameId)).thenReturn(endTurnStatus, doneStatus);
        when(gameEngineService.executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.END_TURN)))
                .thenReturn(ActionResult.success());

        when(gameEngineService.findEvolutionPairs(gameId, playerId)).thenReturn(List.<String[]>of(new String[]{"c1", "t1"}));
        when(gameEngineService.executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.EVOLVE_POKEMON), isNull(), eq("c1"), eq("t1")))
                .thenThrow(new RuntimeException("Invalid evolution"));

        when(gameEngineService.findBasicPokemonsInHand(gameId, playerId)).thenReturn(List.of("cardId"));
        when(gameEngineService.getBenchSize(gameId, playerId)).thenReturn(2);
        when(gameEngineService.executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.PLAY_BASIC_POKEMON), isNull(), eq("cardId"), eq("BENCH")))
                .thenThrow(new RuntimeException("Bench error"));

        when(gameEngineService.findFirstEnergyInHand(gameId, playerId)).thenReturn(Optional.of("e1"));
        when(gameEngineService.executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.ATTACH_ENERGY), isNull(), eq("e1"), isNull()))
                .thenThrow(new RuntimeException("Attach error"));

        assertDoesNotThrow(() -> turnDriver.advanceTurn(gameId, playerId, false, null, true));
    }

    @Test
    void advanceTurn_AttackWithExtraLogsAndThrows() {
        GameStatusResponseDto attackStatus = createStatus("ACTIVE", playerId, Set.of(ActionTypeEnum.USE_ATTACK.name()));
        GameStatusResponseDto doneStatus = createStatus("ACTIVE", UUID.randomUUID(), Set.of());
        when(gameEngineService.getGameStatus(gameId)).thenReturn(attackStatus, doneStatus);

        // First attempt throws exception, falls back to SKIP_ATTACK
        when(gameEngineService.executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.USE_ATTACK), eq("Thund")))
                .thenThrow(new RuntimeException("Attack failed"));

        when(gameEngineService.executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.SKIP_ATTACK)))
                .thenReturn(ActionResult.success());

        turnDriver.advanceTurn(gameId, playerId, true, "Thund");

        verify(gameEngineService).executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.SKIP_ATTACK));
    }

    @Test
    void advanceTurn_AttackSuccessNoMessageWithExtraLogs() {
        GameStatusResponseDto attackStatus = createStatus("ACTIVE", playerId, Set.of(ActionTypeEnum.USE_ATTACK.name()));
        GameStatusResponseDto doneStatus = createStatus("ACTIVE", UUID.randomUUID(), Set.of());
        when(gameEngineService.getGameStatus(gameId)).thenReturn(attackStatus, doneStatus);

        ActionResult successResult = mock(ActionResult.class);
        when(successResult.isSuccess()).thenReturn(true);
        when(successResult.getMessage()).thenReturn(null);
        when(successResult.getExtraLogs()).thenReturn(List.of("Knockout 1", "Knockout 2"));

        when(gameEngineService.executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.USE_ATTACK), eq("Thund")))
                .thenReturn(successResult);

        turnDriver.advanceTurn(gameId, playerId, true, "Thund");

        verify(broadcaster, times(2)).broadcastState(eq(gameId), any());
    }

    @Test
    void advanceTurn_RunActionThrows_ShouldContinue() {
        GameStatusResponseDto drawStatus = createStatus("ACTIVE", playerId, Set.of(ActionTypeEnum.DRAW_CARD.name()));
        GameStatusResponseDto doneStatus = createStatus("ACTIVE", UUID.randomUUID(), Set.of());
        when(gameEngineService.getGameStatus(gameId)).thenReturn(drawStatus, doneStatus);

        when(gameEngineService.executeAction(eq(gameId), eq(playerId), eq(ActionTypeEnum.DRAW_CARD)))
                .thenThrow(new RuntimeException("Draw failed"));

        assertDoesNotThrow(() -> turnDriver.advanceTurn(gameId, playerId, false, null));
    }
}
