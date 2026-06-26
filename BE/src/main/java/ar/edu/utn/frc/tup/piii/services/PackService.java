package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.pack.PackHistoryEntryDto;
import ar.edu.utn.frc.tup.piii.dtos.pack.PackOpenResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.pack.PendingPackDto;
import ar.edu.utn.frc.tup.piii.enums.PackType;

import java.util.List;
import java.util.UUID;

/**
 * Handles the full pack lifecycle: granting, purchasing, opening, and history.
 *
 * <p>Packs follow a two-step flow:
 * <ol>
 *   <li>A pack is <b>granted</b> (status=PENDING, no cards yet) via
 *       {@link #createPendingPack}, {@link #claimFreePack}, or {@link #purchasePack}.</li>
 *   <li>The player <b>opens</b> it via {@link #openPendingPack}, which selects random cards,
 *       updates the collection, and marks the pack as OPENED.</li>
 * </ol>
 *
 * <p>Card counts: WELCOME=10, LEVEL_UP=5, FREE=5, BASIC=5, ADVANCED=10.
 * Prices: BASIC=100 credits, ADVANCED=175 credits.
 */
public interface PackService {

    /**
     * Grants a PENDING pack to the player without opening it.
     * Called internally by AuthService (WELCOME) and LevelService (LEVEL_UP).
     */
    PendingPackDto createPendingPack(UUID playerId, PackType packType);

    /**
     * Validates the 12-hour cooldown, grants a PENDING FREE pack, and registers the claim.
     *
     * @throws ar.edu.utn.frc.tup.piii.exception.FreePackNotAvailableException if cooldown has not expired
     */
    PendingPackDto claimFreePack(UUID playerId);

    /**
     * Deducts credits and grants a PENDING pack. Only valid for BASIC and ADVANCED.
     *
     * @throws ar.edu.utn.frc.tup.piii.exception.InsufficientCreditsException if credits are insufficient
     * @throws IllegalArgumentException if packType is not BASIC or ADVANCED
     */
    PendingPackDto purchasePack(UUID playerId, PackType packType);

    /**
     * Opens a pending pack: selects random cards, adds them to the player's collection
     * (incrementing quantity for duplicates), and marks the pack as OPENED.
     *
     * @throws ar.edu.utn.frc.tup.piii.exception.PackNotFoundException if the pack does not exist
     *         or does not belong to the player
     * @throws IllegalStateException if the pack is already opened
     */
    PackOpenResponseDto openPendingPack(UUID playerId, UUID packId);

    /** Returns all PENDING packs for the player, newest first. */
    List<PendingPackDto> getPendingPacks(UUID playerId);

    /** Returns all OPENED packs for the player with their cards, newest first. */
    List<PackHistoryEntryDto> getHistory(UUID playerId);
}
