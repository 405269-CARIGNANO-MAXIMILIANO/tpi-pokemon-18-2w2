package ar.edu.utn.frc.tup.piii.dtos.response;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public record GameStatusResponseDto(
        UUID gameId,
        String gameState,
        String currentPhase,
        UUID currentTurnPlayerId,
        int turnNumber,
        UUID winnerId,
        Set<String> validActions,
        List<String> phaseHistory
) {}
