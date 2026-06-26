package ar.edu.utn.frc.tup.piii.dtos.pack;

import java.time.LocalDateTime;

/**
 * Response for GET /api/packs/free/status.
 *
 * <p>Tells the frontend whether the player can claim their free pack right now.
 * If not available, {@code minutesRemaining} indicates how long the player
 * must wait before the next free pack becomes available (cooldown: 12 hours).
 *
 * <p>Usage example in the frontend:
 * <pre>
 *   if (status.available()) {
 *       enableOpenButton();
 *   } else {
 *       showCooldownTimer(status.minutesRemaining());
 *   }
 * </pre>
 */
public record FreePackStatusResponseDto(
        /**
         * Whether the player can open a free pack right now.
         * {@code true} if no cooldown record exists or the cooldown has expired.
         */
        boolean available,

        /**
         * Minutes remaining until the next free pack is available.
         * Always {@code 0} when {@code available} is {@code true}.
         */
        long minutesRemaining,

        /**
         * Exact datetime when the next free pack will be available.
         * {@code null} when {@code available} is {@code true}.
         */
        LocalDateTime nextAvailableAt
) {}
