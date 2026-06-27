package ar.edu.utn.frc.tup.piii.dtos.response;

import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;

import java.util.UUID;

public record GameActionResponseDto(
        UUID actionId,
        UUID gameId,
        ActionTypeEnum type,
        boolean success,
        String message,
        TurnPhaseTypeEnum nextPhase,
        String processedAt
) {}
