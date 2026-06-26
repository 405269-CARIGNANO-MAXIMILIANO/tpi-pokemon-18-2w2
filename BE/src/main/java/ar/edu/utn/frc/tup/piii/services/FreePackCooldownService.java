package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.pack.FreePackStatusResponseDto;

import java.util.UUID;

/**
 * Manages the 12-hour cooldown between free pack claims.
 * A player is eligible if they have never claimed a free pack or 12 hours have passed
 * since their last claim.
 */
public interface FreePackCooldownService {

    /** Returns true if the player can claim a free pack right now. */
    boolean canClaimFreePack(UUID playerId);

    /**
     * Records that the player just claimed a free pack, resetting the cooldown.
     * Must be called after the pack is successfully persisted.
     */
    void registerClaim(UUID playerId);

    /** Returns the current free-pack availability status for the player. */
    FreePackStatusResponseDto getStatus(UUID playerId);
}
