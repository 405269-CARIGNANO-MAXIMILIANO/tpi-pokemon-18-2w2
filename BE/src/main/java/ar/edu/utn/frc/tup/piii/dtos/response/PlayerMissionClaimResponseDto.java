package ar.edu.utn.frc.tup.piii.dtos.response;

import java.util.UUID;

public record PlayerMissionClaimResponseDto(
        UUID missionId,
        int creditsAwarded,
        int expAwarded,
        boolean leveledUp,
        boolean bonusUnlocked
) {}
