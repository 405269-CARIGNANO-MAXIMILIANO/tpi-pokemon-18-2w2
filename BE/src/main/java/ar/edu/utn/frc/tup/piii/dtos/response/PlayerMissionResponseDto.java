package ar.edu.utn.frc.tup.piii.dtos.response;

import ar.edu.utn.frc.tup.piii.enums.MissionCategoryEnum;
import ar.edu.utn.frc.tup.piii.enums.MissionStatusEnum;

import java.time.LocalDateTime;
import java.util.UUID;

public record PlayerMissionResponseDto(
        UUID id,
        String name,
        String description,
        MissionCategoryEnum category,
        int currentProgress,
        int targetValue,
        MissionStatusEnum status,
        int creditsReward,
        int expReward,
        String resolvedParam,
        LocalDateTime assignedAt
) {}
