package ar.edu.utn.frc.tup.piii.dtos.response;

import ar.edu.utn.frc.tup.piii.enums.MissionType;
import java.time.LocalDateTime;
import java.util.UUID;

public record MissionResponseDto(
        UUID id,
        MissionType missionType,
        String description,
        int targetValue,
        int currentValue,
        boolean completed,
        int xpReward,
        LocalDateTime completedAt
) {}
