package ar.edu.utn.frc.tup.piii.dtos.request;

import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import jakarta.validation.constraints.NotNull;

public record GameActionRequestDto(
        @NotNull(message = "Action type is required") ActionTypeEnum type,
        String cardId,
        String targetId,
        String attackName
) {}
