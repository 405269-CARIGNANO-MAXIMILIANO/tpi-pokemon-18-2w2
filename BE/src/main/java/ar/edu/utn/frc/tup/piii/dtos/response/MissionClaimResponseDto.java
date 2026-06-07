package ar.edu.utn.frc.tup.piii.dtos.response;

import java.util.UUID;

public record MissionClaimResponseDto (
        UUID missionId,
        int xpEarned,
        boolean leveledUp
){}
