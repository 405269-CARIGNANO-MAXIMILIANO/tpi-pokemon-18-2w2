package ar.edu.utn.frc.tup.piii.dtos.response;

import java.util.List;

/**
 * Public view of a Pokémon in play — identical for owner and opponent,
 * since a Pokémon on the field is always visible to both players.
 */
public record PokemonViewDto(
        String id,
        String name,
        int maxHp,
        int currentHp,
        int damageCounters,
        List<String> attachedEnergies,
        String status,
        List<String> stackableStatuses,
        String imageUrl,
        List<AttackViewDto> attacks,
        String stage,
        CardViewDto equippedTool,
        boolean ex,
        boolean mega,
        int retreatCost
) {
}
