package ar.edu.utn.frc.tup.piii.services;

import java.util.Set;
import java.util.UUID;

public interface WebSocketSessionManager {

    void register(String sessionId, UUID gameId, UUID playerId);

    void unregister(String sessionId);

    boolean isConnected(UUID gameId, UUID playerId);

    Set<UUID> getActivePlayers(UUID gameId);
}
