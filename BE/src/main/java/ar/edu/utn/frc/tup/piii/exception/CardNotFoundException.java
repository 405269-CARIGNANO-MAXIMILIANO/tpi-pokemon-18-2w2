package ar.edu.utn.frc.tup.piii.exception;

/**
 * Thrown when a card ID provided in a deck request is not found in the local cache.
 */
public class CardNotFoundException extends RuntimeException {

    /**
     * @param cardId the card ID that was not found
     */
    public CardNotFoundException(String cardId) {
        super("Card not found in cache: " + cardId);
    }
}
