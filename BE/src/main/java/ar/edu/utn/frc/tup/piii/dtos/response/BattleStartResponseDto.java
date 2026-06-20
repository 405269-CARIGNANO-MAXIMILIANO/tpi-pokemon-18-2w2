package ar.edu.utn.frc.tup.piii.dtos.response;

import java.util.UUID;

public record BattleStartResponseDto(
        UUID gameId,
        String gameState,
        UUID player1Id,
        UUID player2Id,
        String message
) {}
