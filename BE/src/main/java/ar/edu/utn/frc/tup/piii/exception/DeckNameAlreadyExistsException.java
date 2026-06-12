package ar.edu.utn.frc.tup.piii.exception;

/**
 * Thrown when a player tries to create or rename a deck using a name they already have.
 */
public class DeckNameAlreadyExistsException extends RuntimeException {

    /**
     * @param name the duplicate deck name
     */
    public DeckNameAlreadyExistsException(String name) {
        super("You already have a deck named \"" + name + "\"");
    }
}
