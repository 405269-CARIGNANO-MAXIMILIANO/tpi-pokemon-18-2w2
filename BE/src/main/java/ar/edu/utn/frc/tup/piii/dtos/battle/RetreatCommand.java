package ar.edu.utn.frc.tup.piii.dtos.battle;

/**
 * Inbound payload for {@code /app/battle/{id}/retreat}.
 *
 * @param replacementId id of the bench Pokémon that takes the Active spot
 */
public record RetreatCommand(String replacementId) {
}
