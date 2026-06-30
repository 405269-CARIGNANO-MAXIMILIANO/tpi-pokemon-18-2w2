package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.response.GameEventDto;

import java.util.UUID;

public interface GameStateBroadcaster {

    void broadcastState(UUID gameId);

    void broadcastState(UUID gameId, GameEventDto lastEvent);

    void sendStateToPlayer(UUID gameId, UUID playerId);

    void sendError(UUID playerId, String message);
}
