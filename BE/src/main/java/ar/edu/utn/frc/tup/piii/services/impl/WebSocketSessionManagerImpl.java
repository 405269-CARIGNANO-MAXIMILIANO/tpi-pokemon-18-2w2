package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.services.WebSocketSessionManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks active WebSocket sessions per game and player to support reconnection.
 *
 * <p>When a player (re)joins a battle the controller registers their STOMP session here; on
 * disconnect the session is evicted automatically. On reconnection the client requests a fresh
 * snapshot ({@code /app/battle/{id}/sync}) and the manager lets the broadcaster know who is
 * currently present.</p>
 */
@Service
@Slf4j
public class WebSocketSessionManagerImpl implements WebSocketSessionManager {

    private record SessionInfo(UUID gameId, UUID playerId) {
    }

    /** sessionId -> (gameId, playerId) */
    private final Map<String, SessionInfo> sessionsById = new ConcurrentHashMap<>();
    /** gameId -> set of currently connected playerIds */
    private final Map<UUID, Set<UUID>> playersByGame = new ConcurrentHashMap<>();

    @Override
    public void register(String sessionId, UUID gameId, UUID playerId) {
        if (sessionId == null || gameId == null || playerId == null) {
            return;
        }
        sessionsById.put(sessionId, new SessionInfo(gameId, playerId));
        playersByGame.computeIfAbsent(gameId, k -> ConcurrentHashMap.newKeySet()).add(playerId);
        log.debug("Sesión {} registrada — juego {}, jugador {}", sessionId, gameId, playerId);
    }

    @Override
    public void unregister(String sessionId) {
        SessionInfo info = sessionsById.remove(sessionId);
        if (info == null) {
            return;
        }
        Set<UUID> players = playersByGame.get(info.gameId());
        if (players != null) {
            players.remove(info.playerId());
            if (players.isEmpty()) {
                playersByGame.remove(info.gameId());
            }
        }
        log.debug("Sesión {} desconectada — juego {}, jugador {}",
                sessionId, info.gameId(), info.playerId());
    }

    @Override
    public boolean isConnected(UUID gameId, UUID playerId) {
        Set<UUID> players = playersByGame.get(gameId);
        return players != null && players.contains(playerId);
    }

    @Override
    public Set<UUID> getActivePlayers(UUID gameId) {
        return Collections.unmodifiableSet(
                playersByGame.getOrDefault(gameId, Collections.emptySet()));
    }

    @EventListener
    public void onSessionDisconnect(SessionDisconnectEvent event) {
        unregister(event.getSessionId());
    }
}
