package ar.edu.utn.frc.tup.piii.dtos.pack;

import java.time.LocalDateTime;

/**
 * Current free-pack availability for a player.
 * When {@code available} is true, {@code minutesRemaining} is 0 and
 * {@code nextAvailableAt} is null.
 */
public record FreePackStatusResponseDto(
        boolean available,
        long minutesRemaining,
        LocalDateTime nextAvailableAt
) {}
