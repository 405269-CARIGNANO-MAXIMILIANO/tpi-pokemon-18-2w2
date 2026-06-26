package ar.edu.utn.frc.tup.piii.dtos.pack;

import ar.edu.utn.frc.tup.piii.dtos.response.CardResponseDto;
import ar.edu.utn.frc.tup.piii.enums.PackType;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Returned immediately after a player opens a pack.
 * Contains full card details so the frontend can render the opening animation
 * without a second request.
 */
public record PackOpenResponseDto(
        UUID packId,
        PackType packType,
        List<CardResponseDto> cardsObtained,
        LocalDateTime openedAt
) {}
