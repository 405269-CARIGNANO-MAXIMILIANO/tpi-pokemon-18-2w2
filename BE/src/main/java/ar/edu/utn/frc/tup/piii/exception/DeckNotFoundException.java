package ar.edu.utn.frc.tup.piii.exception;

import java.util.UUID;

/**
 * Thrown when a requested deck does not exist or does not belong to the requesting player.
 */
public class DeckNotFoundException extends RuntimeException {

    /**
     * @param deckId   the UUID that was not found
     * @param playerId the UUID of the requesting player
     */
    public DeckNotFoundException(UUID deckId, UUID playerId) {
        super("Deck not found with id=" + deckId + " for player=" + playerId);
    }
}
