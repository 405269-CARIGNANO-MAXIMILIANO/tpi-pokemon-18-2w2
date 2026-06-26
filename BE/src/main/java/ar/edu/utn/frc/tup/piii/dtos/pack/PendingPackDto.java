package ar.edu.utn.frc.tup.piii.dtos.pack;

import ar.edu.utn.frc.tup.piii.enums.PackType;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Represents a pack that has been granted but not yet opened by the player.
 * Returned by GET /api/packs/pending and by the claim/purchase endpoints.
 */
public record PendingPackDto(
        UUID packId,
        PackType packType,
        LocalDateTime grantedAt
) {}
