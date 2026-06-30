package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.battle.AttackCommand;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.dtos.battle.PlayCardCommand;
import ar.edu.utn.frc.tup.piii.dtos.battle.RetreatCommand;
import ar.edu.utn.frc.tup.piii.dtos.battle.SetupCommand;
import ar.edu.utn.frc.tup.piii.dtos.response.GameEventDto;
import ar.edu.utn.frc.tup.piii.engine.model.ActionResult;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.state.ActiveState;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.AiPlayerService;
import ar.edu.utn.frc.tup.piii.services.GameBootstrapService;
import ar.edu.utn.frc.tup.piii.services.GameEngineService;
import ar.edu.utn.frc.tup.piii.services.GameStateBroadcaster;
import ar.edu.utn.frc.tup.piii.services.TurnDriver;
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
    private final AiPlayerService aiPlayerService;
    private final TurnDriver turnDriver;

    @MessageMapping("/battle/{gameId}/setup")
    public void setup(@DestinationVariable UUID gameId,
                      @Payload SetupCommand command,
                      Principal principal,
                      SimpMessageHeaderAccessor headers) {
        UUID playerId = resolvePlayerId(principal);
        registerSession(headers, gameId, playerId);
        // Mid-game (ACTIVE): post-KO replacement → promote the chosen Bench Pokémon.
        // During SETUP: the player picks their initial Active from hand, which starts the match.
        if (gameEngineService.getGameState(gameId) instanceof ActiveState) {
            requireSuccess(gameEngineService.promoteActive(gameId, playerId, command.replacementId()));
            broadcaster.broadcastState(gameId,
                    GameEventDto.of("POKEMON_PLAYED", "Replacement promoted to Active", playerId));
        } else {
            ActionResult setupResult = gameEngineService.chooseActiveAndStart(gameId, playerId, command.replacementId());
            requireSuccess(setupResult);
            String setupMsg = setupResult.getMessage() != null
                    ? setupResult.getMessage()
                    : "Active Pokémon chosen — battle started";

            // If solo game and the game just activated, broadcast the bot's initial placement first
            if (gameEngineService.isSoloGame(gameId)) {
                GameState state = gameEngineService.getGameState(gameId);
                if (state instanceof ActiveState) {
                    UUID botId = GameBootstrapService.AI_OPPONENT_ID;
                    state.getActivePokemon(botId).ifPresent(p ->
                            broadcaster.broadcastState(gameId,
                                    GameEventDto.of("SETUP", p.getName() + " chosen as Active", botId)));
                    for (PokemonCard p : state.getBench(botId)) {
                        broadcaster.broadcastState(gameId,
                                GameEventDto.of("SETUP", p.getName() + " placed on bench.", botId));
                    }
                }
                aiPlayerService.playAiTurnIfNeeded(gameId);
            }
            broadcaster.broadcastState(gameId, GameEventDto.of("SETUP", setupMsg, playerId));
        }
    }

    @MessageMapping("/battle/{gameId}/attack")
    public void attack(@DestinationVariable UUID gameId,
                       @Payload AttackCommand command,
                       Principal principal,
                       SimpMessageHeaderAccessor headers) {
        UUID playerId = resolvePlayerId(principal);
        registerSession(headers, gameId, playerId);
        // Reject an unusable attack up front so it surfaces as an error instead of silently
        // skipping the turn; only on success does the human's attack run and end the turn.
        requireSuccess(gameEngineService.validateAttack(gameId, playerId, command.attackName()));
        // Attack resolves first, then we broadcast turn-end so the log reads:
        // "X used Y for Z damage" → "{player}'s turn ended" → bot actions.
        // In solo the AI plays immediately after; in PvP control passes to the other human.
        ActionResult attackResult = gameEngineService.executeAction(
                gameId, playerId, ActionTypeEnum.USE_ATTACK, command.attackName());
        requireSuccess(attackResult);
        if (attackResult.getMessage() != null) {
            broadcaster.broadcastState(gameId, GameEventDto.of("ATTACK_RESOLVED", attackResult.getMessage(), playerId));
        }
        for (String extraLog : attackResult.getExtraLogs()) {
            broadcaster.broadcastState(gameId, GameEventDto.of("KNOCKOUT", extraLog, playerId));
        }
        broadcaster.broadcastState(gameId,
                GameEventDto.of("TURN_ENDED", principal.getName() + "'s turn ended after attacking", playerId));
        if (gameEngineService.isSoloGame(gameId)) {
            aiPlayerService.playAiTurnIfNeeded(gameId);
        }
    }

    @MessageMapping("/battle/{gameId}/retreat")
    public void retreat(@DestinationVariable UUID gameId,
                        @Payload RetreatCommand command,
                        Principal principal,
                        SimpMessageHeaderAccessor headers) {
        UUID playerId = resolvePlayerId(principal);
        registerSession(headers, gameId, playerId);
        requireSuccess(gameEngineService.retreat(gameId, playerId, command.replacementId()));
        broadcaster.broadcastState(gameId,
                GameEventDto.of("RETREAT_EXECUTED", "Pokémon retreated", playerId));
    }

    @MessageMapping("/battle/{gameId}/playCard")
    public void playCard(@DestinationVariable UUID gameId,
                         @Payload PlayCardCommand command,
                         Principal principal,
                         SimpMessageHeaderAccessor headers) {
        UUID playerId = resolvePlayerId(principal);
        registerSession(headers, gameId, playerId);
        ActionResult playResult = gameEngineService.playCardFromHand(gameId, playerId,
                command.cardId(), command.targetId(), command.zone());
        requireSuccess(playResult);
        String playMsg = playResult.getMessage() != null ? playResult.getMessage() : "Card played.";
        broadcaster.broadcastState(gameId, GameEventDto.of("CARD_PLAYED", playMsg, playerId));
    }

    @MessageMapping("/battle/{gameId}/endTurn")
    public void endTurn(@DestinationVariable UUID gameId,
                        Principal principal,
                        SimpMessageHeaderAccessor headers) {
        UUID playerId = resolvePlayerId(principal);
        registerSession(headers, gameId, playerId);
        // Broadcast skip + turn-end BEFORE the bot plays so the log order is correct.
        broadcaster.broadcastState(gameId,
                GameEventDto.of("TURN_ENDED", principal.getName() + " skipped their attack.", playerId));
        broadcaster.broadcastState(gameId,
                GameEventDto.of("TURN_ENDED", principal.getName() + "'s turn ended.", playerId));
        // Passes the human's turn. In solo the AI then plays; in PvP control passes to the other human.
        if (gameEngineService.isSoloGame(gameId)) {
            aiPlayerService.endHumanTurn(gameId, playerId);
        } else {
            turnDriver.advanceTurn(gameId, playerId, false, null);
            // advanceTurn advances the engine state but does not broadcast — push the new state
            // so both clients see the turn switch immediately without requiring a second press.
            broadcaster.broadcastState(gameId);
        }
    }

    @MessageMapping("/battle/{gameId}/abandon")
    public void abandon(@DestinationVariable UUID gameId,
                        Principal principal,
                        SimpMessageHeaderAccessor headers) {
        UUID playerId = resolvePlayerId(principal);
        registerSession(headers, gameId, playerId);
        // Surrender: the opponent wins. Broadcasting VICTORY_DECLARED drives both clients to the
        // game-over screen (winner shown from the persisted entity).
        gameEngineService.abandonGame(gameId, playerId);
        broadcaster.broadcastState(gameId,
                GameEventDto.of("VICTORY_DECLARED", "Un jugador abandonó la partida"));
    }

    @MessageMapping("/battle/{gameId}/sync")
    public void sync(@DestinationVariable UUID gameId,
                     Principal principal,
                     SimpMessageHeaderAccessor headers) {
        UUID playerId = resolvePlayerId(principal);
        registerSession(headers, gameId, playerId);
        log.info("Player {} re-synchronizes game {}", playerId, gameId);
        broadcaster.sendStateToPlayer(gameId, playerId);
    }

    @MessageExceptionHandler
    @SendToUser(destinations = "/queue/errors", broadcast = false)
    public GameEventDto handleException(Throwable ex) {
        log.warn("Error processing battle action: {}", ex.getMessage());
        return GameEventDto.of("ERROR", ex.getMessage());
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private UUID resolvePlayerId(Principal principal) {
        if (principal == null || principal.getName() == null) {
            throw new IllegalStateException("Sesión WebSocket not authenticated: no principal found");
        }
        return playerRepository.findByUsername(principal.getName())
                .map(PlayerEntity::getId)
                .orElseThrow(() -> new IllegalStateException(
                        "Player not found for username " + principal.getName()));
    }

    private void registerSession(SimpMessageHeaderAccessor headers, UUID gameId, UUID playerId) {
        sessionManager.register(headers.getSessionId(), gameId, playerId);
    }

    /**
     * Surfaces a rejected action to the acting player: throwing routes the message through
     * {@link #handleException} to the player's {@code /user/queue/errors} destination.
     */
    private void requireSuccess(ActionResult result) {
        if (result != null && !result.isSuccess()) {
            throw new IllegalStateException(result.getMessage());
        }
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
