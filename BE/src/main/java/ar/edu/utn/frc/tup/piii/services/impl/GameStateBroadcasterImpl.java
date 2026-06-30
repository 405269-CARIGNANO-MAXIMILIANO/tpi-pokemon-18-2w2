package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.response.GameEventDto;
import ar.edu.utn.frc.tup.piii.dtos.response.GameStateResponseDto;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.entities.GameEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.repositories.GameRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.GameEngineService;
import ar.edu.utn.frc.tup.piii.services.GameStateBroadcaster;
import ar.edu.utn.frc.tup.piii.services.GameStateMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

/**
 * Pushes game-state updates to both players after each action.
 *
 * <p>Each player receives an independently redacted {@link GameStateResponseDto} over their personal
 * user destination {@code /user/queue/battle/{gameId}} (via {@code convertAndSendToUser}), so the
 * opponent's hand, deck order and prize cards are never leaked. Notifications (turn start, KO, prize
 * card taken, special condition, game end) ride along as the {@code lastEvent} of the update.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class GameStateBroadcasterImpl implements GameStateBroadcaster {

    private static final String STATE_DESTINATION_PREFIX = "/queue/battle/";
    private static final String ERROR_DESTINATION = "/queue/errors";

    private final SimpMessagingTemplate messagingTemplate;
    /** PTCG-61 facade — the only engine entry point used here, to read the live state. */
    private final GameEngineService gameEngineService;
    private final GameRepository gameRepository;
    private final PlayerRepository playerRepository;
    private final GameStateMapper mapper;

    /** Broadcasts the current state to both players. */
    @Override
    public void broadcastState(UUID gameId) {
        broadcastState(gameId, null);
    }

    /** Broadcasts the current state to both players, surfacing {@code lastEvent} as a notification. */
    @Override
    public void broadcastState(UUID gameId, GameEventDto lastEvent) {
        GameEntity entity = gameRepository.findById(gameId).orElse(null);
        if (entity == null) {
            log.warn("Broadcast cancelado: juego {} no encontrado", gameId);
            return;
        }
        GameState state = safeLiveState(gameId);
        sendPlayerView(entity, state, entity.getPlayer1Id(), lastEvent);
        sendPlayerView(entity, state, entity.getPlayer2Id(), lastEvent);
    }

    /** Sends the current state to a single player (used on reconnection / sync). */
    @Override
    public void sendStateToPlayer(UUID gameId, UUID playerId) {
        GameEntity entity = gameRepository.findById(gameId).orElse(null);
        if (entity == null) {
            log.warn("Sync cancelado: juego {} no encontrado", gameId);
            return;
        }
        sendPlayerView(entity, safeLiveState(gameId), playerId, null);
    }

    /** Sends an error notification to a single player's error queue. */
    @Override
    public void sendError(UUID playerId, String message) {
        resolveUsername(playerId).ifPresent(username ->
                messagingTemplate.convertAndSendToUser(
                        username, ERROR_DESTINATION, GameEventDto.of("ERROR", message)));
    }

    // ─── Internal helpers ────────────────────────────────────────────────────

    private void sendPlayerView(GameEntity entity, GameState state, UUID playerId, GameEventDto lastEvent) {
        if (playerId == null) {
            return;
        }
        resolveUsername(playerId).ifPresent(username -> {
            GameStateResponseDto view = mapper.toView(entity, state, playerId, lastEvent);
            messagingTemplate.convertAndSendToUser(
                    username, STATE_DESTINATION_PREFIX + entity.getId(), view);
        });
    }

    private GameState safeLiveState(UUID gameId) {
        try {
            return gameEngineService.getGameState(gameId);
        } catch (RuntimeException ex) {
            // Game not loaded in memory (e.g. finished or awaiting reconnection): fall back to entity-only view.
            log.debug("Estado en memoria no disponible para juego {}: {}", gameId, ex.getMessage());
            return null;
        }
    }

    private Optional<String> resolveUsername(UUID playerId) {
        if (playerId == null) {
            return Optional.empty();
        }
        return playerRepository.findById(playerId).map(PlayerEntity::getUsername);
    }
}
