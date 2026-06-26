package ar.edu.utn.frc.tup.piii.dtos.pack;

import ar.edu.utn.frc.tup.piii.dtos.response.CardResponseDto;
import ar.edu.utn.frc.tup.piii.enums.PackType;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * One entry in the player's pack opening history, ordered newest-first.
 * Card details are resolved from the cache so the frontend needs no extra lookups.
 */
public record PackHistoryEntryDto(
        UUID packId,
        PackType packType,
        List<CardResponseDto> cardsObtained,
        LocalDateTime openedAt
) {}
