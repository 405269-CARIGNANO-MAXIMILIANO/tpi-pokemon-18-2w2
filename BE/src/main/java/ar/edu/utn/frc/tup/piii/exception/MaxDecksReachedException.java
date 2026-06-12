package ar.edu.utn.frc.tup.piii.exception;

/**
 * Thrown when a player attempts to create a deck but has already reached the 25-deck limit.
 */
public class MaxDecksReachedException extends RuntimeException {

    public MaxDecksReachedException() {
        super("You have reached the maximum limit of 25 decks");
    }
}
