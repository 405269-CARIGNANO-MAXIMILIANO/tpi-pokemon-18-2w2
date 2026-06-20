package ar.edu.utn.frc.tup.piii.dtos.request;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record BattleStartRequestDto(
        @NotNull(message = "deckId es obligatorio")
        UUID deckId
) {}
