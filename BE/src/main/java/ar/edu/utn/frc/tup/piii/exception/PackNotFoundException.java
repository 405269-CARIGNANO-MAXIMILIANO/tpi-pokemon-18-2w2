package ar.edu.utn.frc.tup.piii.exception;

import java.util.UUID;

/**
 * Thrown when a pack does not exist or does not belong to the requesting player.
 */
public class PackNotFoundException extends RuntimeException {

    public PackNotFoundException(UUID packId, UUID playerId) {
        super("Pack not found with id=" + packId + " for player=" + playerId);
    }
}
