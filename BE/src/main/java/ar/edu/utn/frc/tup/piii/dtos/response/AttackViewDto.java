package ar.edu.utn.frc.tup.piii.dtos.response;

import java.util.List;

/**
 * View of a Pokémon attack for the battle board.
 *
 * @param name       attack name
 * @param damage     base damage
 * @param energyCost one entry per required energy (type name, repeated by its count)
 * @param effectText human-readable effect description
 * @param canUse     whether the Pokémon currently has enough energy to use it
 */
public record AttackViewDto(
        String name,
        int damage,
        List<String> energyCost,
        String effectText,
        boolean canUse
) {
}
