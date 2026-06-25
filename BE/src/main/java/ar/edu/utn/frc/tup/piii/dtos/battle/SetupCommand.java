package ar.edu.utn.frc.tup.piii.dtos.battle;

/**
 * Inbound payload for {@code /app/battle/{id}/setup}.
 *
 * @param replacementId optional id of the bench Pokémon to promote to Active
 *                      (used when choosing a replacement after a knockout); may be null
 *                      when simply confirming the initial board.
 */
public record SetupCommand(String replacementId) {
}
