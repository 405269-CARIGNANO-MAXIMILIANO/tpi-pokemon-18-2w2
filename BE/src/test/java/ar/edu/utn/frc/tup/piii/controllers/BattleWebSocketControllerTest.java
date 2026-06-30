package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.battle.AttackCommand;
import ar.edu.utn.frc.tup.piii.dtos.battle.PlayCardCommand;
import ar.edu.utn.frc.tup.piii.dtos.battle.RetreatCommand;
import ar.edu.utn.frc.tup.piii.dtos.battle.SetupCommand;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.dtos.response.GameEventDto;
import ar.edu.utn.frc.tup.piii.engine.model.ActionResult;
import ar.edu.utn.frc.tup.piii.engine.state.ActiveState;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.AiPlayerService;
import ar.edu.utn.frc.tup.piii.services.GameEngineService;
import ar.edu.utn.frc.tup.piii.services.GameStateBroadcaster;
import ar.edu.utn.frc.tup.piii.services.TurnDriver;
import ar.edu.utn.frc.tup.piii.services.WebSocketSessionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;

import java.security.Principal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BattleWebSocketControllerTest {

    @Mock GameEngineService gameEngineService;
    @Mock GameStateBroadcaster broadcaster;
    @Mock WebSocketSessionManager sessionManager;
    @Mock PlayerRepository playerRepository;
    @Mock AiPlayerService aiPlayerService;
    @Mock TurnDriver turnDriver;
    @Mock SimpMessageHeaderAccessor headers;
    @Mock Principal principal;

    private BattleWebSocketController controller;

    private final UUID gameId = UUID.randomUUID();
    private final UUID playerId = UUID.randomUUID();
    private final String username = "testUser";

    @BeforeEach
    void setUp() {
        controller = new BattleWebSocketController(
                gameEngineService, broadcaster, sessionManager, playerRepository, aiPlayerService, turnDriver
        );
    }

    private void setupPrincipalAndPlayer() {
        when(principal.getName()).thenReturn(username);
        PlayerEntity player = new PlayerEntity();
        player.setId(playerId);
        when(playerRepository.findByUsername(username)).thenReturn(Optional.of(player));
        when(headers.getSessionId()).thenReturn("session-1");
    }

    // ─── resolvePlayerId tests ────────────────────────────────────────────────

    @Test
    void setup_nullPrincipal_throwsIllegalState() {
        SetupCommand command = new SetupCommand(UUID.randomUUID().toString());
        assertThatThrownBy(() -> controller.setup(gameId, command, null, headers))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not authenticated");
    }

    @Test
    void setup_principalNullName_throwsIllegalState() {
        when(principal.getName()).thenReturn(null);
        SetupCommand command = new SetupCommand(UUID.randomUUID().toString());
        assertThatThrownBy(() -> controller.setup(gameId, command, principal, headers))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not authenticated");
    }

    @Test
    void setup_playerNotFound_throwsIllegalState() {
        when(principal.getName()).thenReturn(username);
        when(playerRepository.findByUsername(username)).thenReturn(Optional.empty());
        SetupCommand command = new SetupCommand(UUID.randomUUID().toString());
        assertThatThrownBy(() -> controller.setup(gameId, command, principal, headers))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Player not found");
    }

    // ─── setup() tests ────────────────────────────────────────────────────────

    @Test
    void setup_activeState_promotesActive() {
        setupPrincipalAndPlayer();
        String replacementId = UUID.randomUUID().toString();
        SetupCommand command = new SetupCommand(replacementId);

        when(gameEngineService.getGameState(gameId)).thenReturn(mock(ActiveState.class));
        when(gameEngineService.promoteActive(gameId, playerId, replacementId))
                .thenReturn(ActionResult.success("Promoted"));

        controller.setup(gameId, command, principal, headers);

        verify(gameEngineService).promoteActive(gameId, playerId, replacementId);
        verify(broadcaster).broadcastState(eq(gameId), any(GameEventDto.class));
    }

    @Test
    void setup_setupState_choosesActiveAndStarts_soloGame() {
        setupPrincipalAndPlayer();
        String replacementId = UUID.randomUUID().toString();
        SetupCommand command = new SetupCommand(replacementId);

        when(gameEngineService.getGameState(gameId)).thenReturn(null); // not ActiveState
        ActionResult result = ActionResult.success("Ready");
        when(gameEngineService.chooseActiveAndStart(gameId, playerId, replacementId)).thenReturn(result);
        when(gameEngineService.isSoloGame(gameId)).thenReturn(true);

        controller.setup(gameId, command, principal, headers);

        verify(gameEngineService).chooseActiveAndStart(gameId, playerId, replacementId);
        verify(aiPlayerService).playAiTurnIfNeeded(gameId);
        verify(broadcaster).broadcastState(eq(gameId), any(GameEventDto.class));
    }

    @Test
    void setup_setupState_choosesActiveAndStarts_pvpGame() {
        setupPrincipalAndPlayer();
        String replacementId = UUID.randomUUID().toString();
        SetupCommand command = new SetupCommand(replacementId);

        when(gameEngineService.getGameState(gameId)).thenReturn(null);
        ActionResult result = ActionResult.success(null); // null message
        when(gameEngineService.chooseActiveAndStart(gameId, playerId, replacementId)).thenReturn(result);
        when(gameEngineService.isSoloGame(gameId)).thenReturn(false);

        controller.setup(gameId, command, principal, headers);

        verify(aiPlayerService, never()).playAiTurnIfNeeded(any());
        verify(broadcaster).broadcastState(eq(gameId), any(GameEventDto.class));
    }

    @Test
    void setup_failedResult_throwsIllegalState() {
        setupPrincipalAndPlayer();
        SetupCommand command = new SetupCommand(UUID.randomUUID().toString());

        when(gameEngineService.getGameState(gameId)).thenReturn(null);
        when(gameEngineService.chooseActiveAndStart(any(), any(), any()))
                .thenReturn(ActionResult.failure("Setup failed"));

        assertThatThrownBy(() -> controller.setup(gameId, command, principal, headers))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Setup failed");
    }

    // ─── attack() tests ───────────────────────────────────────────────────────

    @Test
    void attack_success_soloGame_broadcastsAndRunsAi() {
        setupPrincipalAndPlayer();
        AttackCommand command = new AttackCommand("Ember", null);

        when(gameEngineService.validateAttack(gameId, playerId, "Ember"))
                .thenReturn(ActionResult.success());
        ActionResult attackResult = ActionResult.successWithTransition(null, "Ember did 30 damage", List.of());
        when(gameEngineService.executeAction(any(), any(), any(), any())).thenReturn(attackResult);
        when(gameEngineService.isSoloGame(gameId)).thenReturn(true);

        controller.attack(gameId, command, principal, headers);

        verify(aiPlayerService).playAiTurnIfNeeded(gameId);
        verify(broadcaster, atLeastOnce()).broadcastState(eq(gameId), any(GameEventDto.class));
    }

    @Test
    void attack_withExtraLogs_broadcastsKnockouts() {
        setupPrincipalAndPlayer();
        AttackCommand command = new AttackCommand("Waterfall", null);

        when(gameEngineService.validateAttack(any(), any(), any())).thenReturn(ActionResult.success());
        ActionResult attackResult = ActionResult.successWithTransition(null, "Hit!", List.of("Charmander was knocked out!"));
        when(gameEngineService.executeAction(any(), any(), any(), any())).thenReturn(attackResult);
        when(gameEngineService.isSoloGame(gameId)).thenReturn(false);

        controller.attack(gameId, command, principal, headers);

        // One ATTACK_RESOLVED + one KNOCKOUT + one TURN_ENDED
        verify(broadcaster, times(3)).broadcastState(eq(gameId), any(GameEventDto.class));
    }

    @Test
    void attack_nullMessage_doesNotBroadcastAttackResolved() {
        setupPrincipalAndPlayer();
        AttackCommand command = new AttackCommand("Tackle", null);

        when(gameEngineService.validateAttack(any(), any(), any())).thenReturn(ActionResult.success());
        ActionResult attackResult = ActionResult.successWithTransition(null, null, List.of());
        when(gameEngineService.executeAction(any(), any(), any(), any())).thenReturn(attackResult);
        when(gameEngineService.isSoloGame(gameId)).thenReturn(false);

        controller.attack(gameId, command, principal, headers);

        // Only TURN_ENDED broadcast (no ATTACK_RESOLVED because message is null)
        verify(broadcaster, times(1)).broadcastState(eq(gameId), any(GameEventDto.class));
    }

    @Test
    void attack_validateFails_throwsIllegalState() {
        setupPrincipalAndPlayer();
        AttackCommand command = new AttackCommand("Tackle", null);

        when(gameEngineService.validateAttack(any(), any(), any()))
                .thenReturn(ActionResult.failure("No energy"));

        assertThatThrownBy(() -> controller.attack(gameId, command, principal, headers))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("No energy");
    }

    // ─── retreat() tests ──────────────────────────────────────────────────────

    @Test
    void retreat_success_broadcasts() {
        setupPrincipalAndPlayer();
        UUID replacementId = UUID.randomUUID();
        String replacementStr = replacementId.toString();
        RetreatCommand command = new RetreatCommand(replacementStr);

        when(gameEngineService.retreat(gameId, playerId, replacementStr))
                .thenReturn(ActionResult.success());

        controller.retreat(gameId, command, principal, headers);

        verify(broadcaster).broadcastState(eq(gameId), any(GameEventDto.class));
    }

    @Test
    void retreat_failure_throwsIllegalState() {
        setupPrincipalAndPlayer();
        RetreatCommand command = new RetreatCommand(UUID.randomUUID().toString());

        when(gameEngineService.retreat(any(), any(), any()))
                .thenReturn(ActionResult.failure("Cannot retreat"));

        assertThatThrownBy(() -> controller.retreat(gameId, command, principal, headers))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Cannot retreat");
    }

    // ─── playCard() tests ─────────────────────────────────────────────────────

    @Test
    void playCard_success_broadcasts() {
        setupPrincipalAndPlayer();
        PlayCardCommand command = new PlayCardCommand("card-1", null, null);

        when(gameEngineService.playCardFromHand(any(), any(), any(), any(), any()))
                .thenReturn(ActionResult.success("Potion played"));

        controller.playCard(gameId, command, principal, headers);

        verify(broadcaster).broadcastState(eq(gameId), any(GameEventDto.class));
    }

    @Test
    void playCard_nullMessage_defaultsMessage() {
        setupPrincipalAndPlayer();
        PlayCardCommand command = new PlayCardCommand("card-1", null, null);

        when(gameEngineService.playCardFromHand(any(), any(), any(), any(), any()))
                .thenReturn(ActionResult.success(null));

        controller.playCard(gameId, command, principal, headers);

        verify(broadcaster).broadcastState(eq(gameId), argThat(evt -> "CARD_PLAYED".equals(evt.type())));
    }

    @Test
    void playCard_failure_throwsIllegalState() {
        setupPrincipalAndPlayer();
        PlayCardCommand command = new PlayCardCommand("card-1", null, null);

        when(gameEngineService.playCardFromHand(any(), any(), any(), any(), any()))
                .thenReturn(ActionResult.failure("Card not in hand"));

        assertThatThrownBy(() -> controller.playCard(gameId, command, principal, headers))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Card not in hand");
    }

    // ─── endTurn() tests ──────────────────────────────────────────────────────

    @Test
    void endTurn_soloGame_callsAiEndHumanTurn() {
        setupPrincipalAndPlayer();

        when(gameEngineService.isSoloGame(gameId)).thenReturn(true);

        controller.endTurn(gameId, principal, headers);

        verify(aiPlayerService).endHumanTurn(gameId, playerId);
        verify(broadcaster, times(2)).broadcastState(eq(gameId), any(GameEventDto.class));
    }

    @Test
    void endTurn_pvpGame_callsAdvanceTurnAndBroadcasts() {
        setupPrincipalAndPlayer();

        when(gameEngineService.isSoloGame(gameId)).thenReturn(false);

        controller.endTurn(gameId, principal, headers);

        verify(turnDriver).advanceTurn(gameId, playerId, false, null);
        verify(broadcaster).broadcastState(gameId);
    }

    // ─── abandon() tests ──────────────────────────────────────────────────────

    @Test
    void abandon_callsAbandonAndBroadcasts() {
        setupPrincipalAndPlayer();

        controller.abandon(gameId, principal, headers);

        verify(gameEngineService).abandonGame(gameId, playerId);
        verify(broadcaster).broadcastState(eq(gameId), any(GameEventDto.class));
    }

    // ─── sync() tests ─────────────────────────────────────────────────────────

    @Test
    void sync_sendsStatToPlayer() {
        setupPrincipalAndPlayer();

        controller.sync(gameId, principal, headers);

        verify(broadcaster).sendStateToPlayer(gameId, playerId);
    }

    // ─── handleException() tests ──────────────────────────────────────────────

    @Test
    void handleException_returnsErrorEvent() {
        GameEventDto event = controller.handleException(new RuntimeException("Test error"));
        assertThat(event.type()).isEqualTo("ERROR");
        assertThat(event.message()).isEqualTo("Test error");
    }

    @Test
    void handleException_nullMessage_returnsErrorEvent() {
        GameEventDto event = controller.handleException(new RuntimeException());
        assertThat(event.type()).isEqualTo("ERROR");
    }

    // ─── requireSuccess with null result ─────────────────────────────────────

    @Test
    void playCard_successResult_broadcasts() {
        setupPrincipalAndPlayer();
        PlayCardCommand command = new PlayCardCommand("card-2", null, null);

        when(gameEngineService.playCardFromHand(any(), any(), any(), any(), any()))
                .thenReturn(ActionResult.success("Card played successfully"));

        controller.playCard(gameId, command, principal, headers);

        verify(broadcaster).broadcastState(eq(gameId), any(GameEventDto.class));
    }
}
