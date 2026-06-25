package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.battle.AttackCommand;
import ar.edu.utn.frc.tup.piii.dtos.battle.PlayCardCommand;
import ar.edu.utn.frc.tup.piii.dtos.battle.RetreatCommand;
import ar.edu.utn.frc.tup.piii.dtos.battle.SetupCommand;
import ar.edu.utn.frc.tup.piii.dtos.response.GameEventDto;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.GameEngineService;
import ar.edu.utn.frc.tup.piii.services.GameStateBroadcaster;
import ar.edu.utn.frc.tup.piii.services.WebSocketSessionManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.Map;
import java.util.UUID;

/**
 * Entry point for real-time battle actions sent by clients over STOMP.
 *
 * <p>All destinations are prefixed with {@code /app} (see {@code WebSocketConfig}):
 * {@code /app/battle/{id}/setup|attack|retreat|playCard|endTurn} and {@code /sync} for reconnection.
 * Every action is delegated to the {@link GameEngineService} facade (PTCG-61, the single engine
 * entry point) and the resulting state is pushed back to both players via
 * {@link GameStateBroadcaster}.</p>
 *
 * <p>The acting player is taken from the authenticated STOMP {@link Principal} (bound at CONNECT by
 * the JWT interceptor); clients cannot spoof another player's id.</p>
 */
@Controller
@RequiredArgsConstructor
@Slf4j
public class BattleWebSocketController {

    private final GameEngineService gameEngineService;
    private final GameStateBroadcaster broadcaster;
    private final WebSocketSessionManager sessionManager;
    private final PlayerRepository playerRepository;

    @MessageMapping("/battle/{gameId}/setup")
    public void setup(@DestinationVariable UUID gameId,
                      @Payload SetupCommand command,
                      Principal principal,
                      SimpMessageHeaderAccessor headers) {
        UUID playerId = resolvePlayerId(principal);
        registerSession(headers, gameId, playerId);
        // The facade currently exposes a generic action; promotion/replacement details
        // (command.replacementId) are forwarded once PTCG-61 accepts targeted parameters.
        gameEngineService.executeAction(gameId, playerId, ActionTypeEnum.CHOOSE_ACTIVE_POKEMON);
        broadcaster.broadcastState(gameId,
                GameEventDto.of("SETUP", "Pokémon inicial colocado"));
    }

    @MessageMapping("/battle/{gameId}/attack")
    public void attack(@DestinationVariable UUID gameId,
                       @Payload AttackCommand command,
                       Principal principal,
                       SimpMessageHeaderAccessor headers) {
        UUID playerId = resolvePlayerId(principal);
        registerSession(headers, gameId, playerId);
        gameEngineService.executeAction(gameId, playerId, ActionTypeEnum.USE_ATTACK);
        broadcaster.broadcastState(gameId,
                GameEventDto.of("ATTACK_RESOLVED",
                        "Ataque ejecutado: " + safe(command.attackName())));
    }

    @MessageMapping("/battle/{gameId}/retreat")
    public void retreat(@DestinationVariable UUID gameId,
                        @Payload RetreatCommand command,
                        Principal principal,
                        SimpMessageHeaderAccessor headers) {
        UUID playerId = resolvePlayerId(principal);
        registerSession(headers, gameId, playerId);
        gameEngineService.executeAction(gameId, playerId, ActionTypeEnum.RETREAT_POKEMON);
        broadcaster.broadcastState(gameId,
                GameEventDto.of("RETREAT_EXECUTED", "Pokémon retirado"));
    }

    @MessageMapping("/battle/{gameId}/playCard")
    public void playCard(@DestinationVariable UUID gameId,
                         @Payload PlayCardCommand command,
                         Principal principal,
                         SimpMessageHeaderAccessor headers) {
        UUID playerId = resolvePlayerId(principal);
        registerSession(headers, gameId, playerId);
        ActionTypeEnum action = isEnergyZone(command)
                ? ActionTypeEnum.ATTACH_ENERGY
                : ActionTypeEnum.PLAY_BASIC_POKEMON;
        gameEngineService.executeAction(gameId, playerId, action);
        broadcaster.broadcastState(gameId,
                GameEventDto.of(action.name(), "Carta jugada"));
    }

    @MessageMapping("/battle/{gameId}/endTurn")
    public void endTurn(@DestinationVariable UUID gameId,
                        Principal principal,
                        SimpMessageHeaderAccessor headers) {
        UUID playerId = resolvePlayerId(principal);
        registerSession(headers, gameId, playerId);
        gameEngineService.executeAction(gameId, playerId, ActionTypeEnum.END_TURN);
        broadcaster.broadcastState(gameId,
                GameEventDto.of("TURN_ENDED", "Fin del turno"));
    }

    /**
     * Reconnection hook: the client requests the latest state for a game it is rejoining.
     * Only the requesting player receives the snapshot.
     */
    @MessageMapping("/battle/{gameId}/sync")
    public void sync(@DestinationVariable UUID gameId,
                     Principal principal,
                     SimpMessageHeaderAccessor headers) {
        UUID playerId = resolvePlayerId(principal);
        registerSession(headers, gameId, playerId);
        log.info("Jugador {} re-sincroniza juego {}", playerId, gameId);
        broadcaster.sendStateToPlayer(gameId, playerId);
    }

    /**
     * Reports any error raised while handling a battle action back to the offending player only.
     */
    @MessageExceptionHandler
    @SendToUser(destinations = "/queue/errors", broadcast = false)
    public GameEventDto handleException(Throwable ex) {
        log.warn("Error procesando acción de batalla: {}", ex.getMessage());
        return new GameEventDto("ERROR", ex.getMessage(), Map.of());
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private UUID resolvePlayerId(Principal principal) {
        if (principal == null || principal.getName() == null) {
            throw new IllegalStateException("Sesión WebSocket no autenticada");
        }
        return playerRepository.findByUsername(principal.getName())
                .map(PlayerEntity::getId)
                .orElseThrow(() -> new IllegalStateException(
                        "Jugador no encontrado para el usuario " + principal.getName()));
    }

    private void registerSession(SimpMessageHeaderAccessor headers, UUID gameId, UUID playerId) {
        sessionManager.register(headers.getSessionId(), gameId, playerId);
    }

    private boolean isEnergyZone(PlayCardCommand command) {
        return command != null && "ENERGY".equalsIgnoreCase(command.zone());
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
