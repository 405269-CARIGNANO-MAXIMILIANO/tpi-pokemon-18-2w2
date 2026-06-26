package ar.edu.utn.frc.tup.piii.dtos.pack;

import ar.edu.utn.frc.tup.piii.dtos.response.CardResponseDto;
import ar.edu.utn.frc.tup.piii.enums.PackType;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Response returned when a player opens a pack.
 *
 * <p>Contains the full detail of each card obtained so the frontend can
 * immediately display the opening animation without a second request.
 *
 * <p>Card count per pack type:
 * <ul>
 *   <li>WELCOME  — 10 cards (granted on first login)</li>
 *   <li>LEVEL_UP — 5 cards  (granted each time the player levels up)</li>
 *   <li>FREE     — 5 cards  (available every 12 hours)</li>
 *   <li>BASIC    — 5 cards  (purchased for 100 credits)</li>
 *   <li>ADVANCED — 10 cards (purchased for 175 credits)</li>
 * </ul>
 */
public record PackOpenResponseDto(
        /** Unique identifier of the pack record persisted in the database. */
        UUID packId,

        /** Type of pack that was opened. */
        PackType packType,

        /**
         * Full card objects obtained in this opening, in the order they were drawn.
         * The list size matches the card count defined for the pack type.
         */
        List<CardResponseDto> cardsObtained,

        /** Timestamp when the pack was opened (matches the persisted opened_at value). */
        LocalDateTime openedAt
) {}
