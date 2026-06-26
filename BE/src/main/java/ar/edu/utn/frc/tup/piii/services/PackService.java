package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.pack.PackHistoryEntryDto;
import ar.edu.utn.frc.tup.piii.dtos.pack.PackOpenResponseDto;
import ar.edu.utn.frc.tup.piii.enums.PackType;

import java.util.List;
import java.util.UUID;

/**
 * Handles pack opening, collection updates, and purchase validation.
 *
 * <p>Card counts per type: WELCOME=10, LEVEL_UP=5, FREE=5, BASIC=5, ADVANCED=10.
 * Purchase prices: BASIC=100 credits, ADVANCED=175 credits.
 * Cards are selected randomly from the full XY1 pool.
 * Duplicate cards increment the existing quantity in player_collection.
 */
public interface PackService {

    /**
     * Opens a pack for the player, adds the cards to their collection, and
     * persists the pack record. Used internally by auth (WELCOME) and level (LEVEL_UP)
     * services, and directly by the controller for FREE packs.
     */
    PackOpenResponseDto openPack(UUID playerId, PackType packType);

    /**
     * Validates the player has enough credits, deducts them, then calls {@link #openPack}.
     * Only valid for BASIC and ADVANCED pack types.
     *
     * @throws ar.edu.utn.frc.tup.piii.exception.InsufficientCreditsException if credits are insufficient
     * @throws IllegalArgumentException if packType is not BASIC or ADVANCED
     */
    PackOpenResponseDto purchasePack(UUID playerId, PackType packType);

    /** Returns the player's full pack opening history, newest first. */
    List<PackHistoryEntryDto> getHistory(UUID playerId);
}
