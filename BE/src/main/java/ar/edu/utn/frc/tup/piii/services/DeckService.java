package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.deck.CreateDeckRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.deck.DeckResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.deck.UpdateDeckRequestDto;

import java.util.List;
import java.util.UUID;

/**
 * Contract for all Deck Builder operations.
 *
 * <p>Implementations must:
 * <ul>
 *   <li>Resolve card IDs against the in-memory cache before any persistence call.</li>
 *   <li>Run {@code DeckValidator} before saving or updating a deck.</li>
 *   <li>Enforce ownership: a player may only read and modify their own decks.</li>
 * </ul>
 *
 * <p>The concrete implementation lives in
 * {@code ar.edu.utn.frc.tup.piii.services.impl.DeckServiceImpl}.
 */
public interface DeckService {

    /**
     * Returns all decks that belong to the given player, ordered by creation date descending.
     *
     * @param playerId the UUID of the requesting player
     * @return list of deck response DTOs; never {@code null}, may be empty
     */
    List<DeckResponseDto> getDecksForPlayer(UUID playerId);

    /**
     * Returns a single deck by ID, enforcing that it belongs to the requesting player.
     *
     * @param deckId   the UUID of the deck to retrieve
     * @param playerId the UUID of the requesting player
     * @return the deck response DTO
     * @throws ar.edu.utn.frc.tup.piii.exception.DeckNotFoundException if the deck does not
     *         exist or does not belong to the player
     */
    DeckResponseDto getDeck(UUID deckId, UUID playerId);

    /**
     * Creates a new deck for the given player after resolving cards from cache and
     * running full validation.
     *
     * <p>The deck is persisted even when validation fails (allowing work-in-progress
     * decks to be saved), but the {@code valid} flag in the response will reflect the
     * actual validation outcome and any issues found will be listed.
     *
     * @param playerId the UUID of the player creating the deck
     * @param request  the deck name and ordered list of card IDs
     * @return the persisted deck as a response DTO including the validation result
     * @throws ar.edu.utn.frc.tup.piii.exception.MaxDecksReachedException if the player
     *         already owns 25 decks
     * @throws ar.edu.utn.frc.tup.piii.exception.DeckNameAlreadyExistsException if the player
     *         already has a deck with the same name
     * @throws ar.edu.utn.frc.tup.piii.exception.CardNotFoundException if any card ID in the
     *         request is not found in the local cache
     */
    DeckResponseDto createDeck(UUID playerId, CreateDeckRequestDto request);

    /**
     * Replaces the name and card list of an existing deck, then re-runs validation.
     *
     * @param deckId   the UUID of the deck to update
     * @param playerId the UUID of the requesting player (ownership check)
     * @param request  the new name and replacement card list
     * @return the updated deck as a response DTO including the new validation result
     * @throws ar.edu.utn.frc.tup.piii.exception.DeckNotFoundException if the deck does not
     *         exist or does not belong to the player
     * @throws ar.edu.utn.frc.tup.piii.exception.DeckNameAlreadyExistsException if the new
     *         name is already used by another deck of the same player
     * @throws ar.edu.utn.frc.tup.piii.exception.CardNotFoundException if any card ID in the
     *         request is not found in the local cache
     */
    DeckResponseDto updateDeck(UUID deckId, UUID playerId, UpdateDeckRequestDto request);

    /**
     * Permanently deletes a deck belonging to the given player.
     *
     * @param deckId   the UUID of the deck to delete
     * @param playerId the UUID of the requesting player (ownership check)
     * @throws ar.edu.utn.frc.tup.piii.exception.DeckNotFoundException if the deck does not
     *         exist or does not belong to the player
     */
    void deleteDeck(UUID deckId, UUID playerId);
}
