package ar.edu.utn.frc.tup.piii.dtos.pack;

import ar.edu.utn.frc.tup.piii.dtos.response.CardResponseDto;
import ar.edu.utn.frc.tup.piii.enums.PackType;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Represents a single pack entry in the player's opening history.
 *
 * <p>Returned as elements of the list from GET /api/packs/history.
 * Each entry corresponds to one row in the {@code packs} table and contains
 * the full card details of what the player obtained — not just the IDs —
 * so the frontend can render the history without additional lookups.
 *
 * <p>Entries are ordered newest-first (by {@code openedAt} descending).
 */
public record PackHistoryEntryDto(
        /** Unique identifier of this pack record. */
        UUID packId,

        /** Type of pack that was opened. */
        PackType packType,

        /**
         * Full card details for every card obtained in this pack.
         * Resolved from the card cache using the IDs stored in {@code cards_obtained} JSONB.
         */
        List<CardResponseDto> cardsObtained,

        /** Timestamp when this pack was opened. */
        LocalDateTime openedAt
) {}
