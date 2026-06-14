package ar.edu.utn.frc.tup.piii.dtos.response;

import java.util.UUID;

public record RankingEntryDto(
        int position,
        UUID playerId,
        String username,
        String avatarUrl,
        int elo,
        String rankName,
        int wins,
        int losses
) {}
