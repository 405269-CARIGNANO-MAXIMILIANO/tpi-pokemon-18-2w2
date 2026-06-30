package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.response.MatchmakingStatusDto;

import java.util.UUID;

public interface MatchmakingService {

    MatchmakingStatusDto join(UUID playerId, UUID deckId);

    MatchmakingStatusDto status(UUID playerId);

    void cancel(UUID playerId);
}
