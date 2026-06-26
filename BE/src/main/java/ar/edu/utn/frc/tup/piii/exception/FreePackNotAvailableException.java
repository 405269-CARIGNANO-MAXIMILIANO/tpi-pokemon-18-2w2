package ar.edu.utn.frc.tup.piii.exception;

/**
 * Thrown when a player attempts to claim a free pack before the 12-hour cooldown has expired.
 */
public class FreePackNotAvailableException extends RuntimeException {

    public FreePackNotAvailableException(long minutesRemaining) {
        super("Free pack not available yet. Try again in " + minutesRemaining + " minute(s).");
    }
}
