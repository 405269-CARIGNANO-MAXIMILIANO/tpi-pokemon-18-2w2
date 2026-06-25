package ar.edu.utn.frc.tup.piii.dtos.battle;

/**
 * Inbound payload for {@code /app/battle/{id}/playCard}.
 *
 * @param cardId   id of the card being played from hand
 * @param targetId optional target Pokémon (e.g. the Pokémon receiving energy / evolution)
 * @param zone     optional destination zone hint; {@code "ENERGY"} marks an energy attachment
 */
public record PlayCardCommand(String cardId, String targetId, String zone) {
}
