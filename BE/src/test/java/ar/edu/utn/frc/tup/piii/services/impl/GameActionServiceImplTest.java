package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.request.GameActionRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.response.GameActionResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerProfileResponseDto;
import ar.edu.utn.frc.tup.piii.engine.model.ActionResult;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import ar.edu.utn.frc.tup.piii.exception.NotYourTurnException;
import ar.edu.utn.frc.tup.piii.services.GameEngineService;
import ar.edu.utn.frc.tup.piii.services.PlayerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GameActionServiceImplTest {

    @Mock private GameEngineService gameEngineService;
    @Mock private PlayerService playerService;

    private GameActionServiceImpl service;

    private final UUID gameId = UUID.randomUUID();
    private final UUID playerId = UUID.randomUUID();
    private final String username = "ash";

    @BeforeEach
    void setUp() {
        service = new GameActionServiceImpl(gameEngineService, playerService);
    }

    private PlayerProfileResponseDto profile() {
        return new PlayerProfileResponseDto(playerId, username, "ash@mail.com", null,
                LocalDateTime.now(), 1000, "Gold", 50);
    }

    // success path
    @Test
    void processAction_success_returnsResponse() {
        GameActionRequestDto req = new GameActionRequestDto(ActionTypeEnum.DRAW_CARD, null, null, null);
        when(playerService.getPlayerProfile(username)).thenReturn(profile());
        when(gameEngineService.executeAction(gameId, playerId, ActionTypeEnum.DRAW_CARD))
                .thenReturn(ActionResult.success("drawn"));

        GameActionResponseDto resp = service.processAction(gameId, username, req);

        assertThat(resp.success()).isTrue();
        assertThat(resp.message()).isEqualTo("drawn");
        assertThat(resp.gameId()).isEqualTo(gameId);
    }

    // failure path (action rejected but no exception)
    @Test
    void processAction_actionRejected_returnsFailureResponse() {
        GameActionRequestDto req = new GameActionRequestDto(ActionTypeEnum.END_TURN, null, null, null);
        when(playerService.getPlayerProfile(username)).thenReturn(profile());
        when(gameEngineService.executeAction(gameId, playerId, ActionTypeEnum.END_TURN))
                .thenReturn(ActionResult.failure("not your turn"));

        GameActionResponseDto resp = service.processAction(gameId, username, req);

        assertThat(resp.success()).isFalse();
        assertThat(resp.message()).isEqualTo("not your turn");
    }

    // IllegalStateException → NotYourTurnException
    @Test
    void processAction_illegalState_throwsNotYourTurnException() {
        GameActionRequestDto req = new GameActionRequestDto(ActionTypeEnum.USE_ATTACK, null, null, null);
        when(playerService.getPlayerProfile(username)).thenReturn(profile());
        when(gameEngineService.executeAction(gameId, playerId, ActionTypeEnum.USE_ATTACK))
                .thenThrow(new IllegalStateException("not your turn"));

        assertThatThrownBy(() -> service.processAction(gameId, username, req))
                .isInstanceOf(NotYourTurnException.class)
                .hasMessageContaining("not your turn");
    }
}
