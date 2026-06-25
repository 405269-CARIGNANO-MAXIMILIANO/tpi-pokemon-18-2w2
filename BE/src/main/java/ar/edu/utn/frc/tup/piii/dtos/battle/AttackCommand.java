package ar.edu.utn.frc.tup.piii.dtos.battle;

/**
 * Inbound payload for {@code /app/battle/{id}/attack}.
 *
 * @param attackName name of the attack declared by the active Pokémon
 * @param targetId   id of the targeted Pokémon (defaults to the opponent's Active)
 */
public record AttackCommand(String attackName, String targetId) {
}
