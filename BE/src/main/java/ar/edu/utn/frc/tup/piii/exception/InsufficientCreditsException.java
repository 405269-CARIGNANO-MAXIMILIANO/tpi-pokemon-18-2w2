package ar.edu.utn.frc.tup.piii.exception;

/**
 * Thrown when a player attempts to purchase a pack but does not have enough credits.
 */
public class InsufficientCreditsException extends RuntimeException {

    public InsufficientCreditsException(int required, int available) {
        super("Insufficient credits: required=" + required + ", available=" + available);
    }
}
