package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.enums.StatusEffectEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;

/**
 * PTCG-48: Handles mutually exclusive status effects (ASLEEP, CONFUSED, PARALYZED).
 * Applying a new exclusive effect always replaces the previous one.
 */
@Component
@Slf4j
public class ExclusiveStatusHandler {

    private static final Set<StatusEffectEnum> EXCLUSIVE_GROUP = Set.of(
            StatusEffectEnum.ASLEEP,
            StatusEffectEnum.CONFUSED,
            StatusEffectEnum.PARALYZED
    );

    public boolean applyExclusiveStatus(PokemonCard pokemon, StatusEffectEnum newStatus) {
        if (!EXCLUSIVE_GROUP.contains(newStatus)) {
            throw new IllegalArgumentException(
                    newStatus + " no es un efecto exclusivo. Usá applyStackableEffect().");
        }

        StatusEffectEnum current = pokemon.getPrimaryStatus();

        if (current == newStatus) {
            log.debug("{} ya tiene {}. Sin cambio.", pokemon.getName(), newStatus);
            return false;
        }

        if (current != StatusEffectEnum.NONE) {
            log.info("{}: {} reemplazado por {}", pokemon.getName(), current, newStatus);
        }

        removeConflictingStatuses(pokemon, newStatus);
        pokemon.setPrimaryStatus(newStatus);
        return true;
    }

    public void removeConflictingStatuses(PokemonCard pokemon, StatusEffectEnum newStatus) {
        StatusEffectEnum current = pokemon.getPrimaryStatus();
        if (EXCLUSIVE_GROUP.contains(current) && current != newStatus) {
            pokemon.setPrimaryStatus(StatusEffectEnum.NONE);
            log.debug("{}: {} removido por conflicto con {}", pokemon.getName(), current, newStatus);
        }
    }

    public Set<StatusEffectEnum> getConflictingEffects(PokemonCard pokemon, StatusEffectEnum newStatus) {
        Set<StatusEffectEnum> conflicts = new HashSet<>();
        StatusEffectEnum current = pokemon.getPrimaryStatus();
        if (EXCLUSIVE_GROUP.contains(current) && current != newStatus) {
            conflicts.add(current);
        }
        return conflicts;
    }

    public boolean isExclusive(StatusEffectEnum effect) {
        return EXCLUSIVE_GROUP.contains(effect);
    }
}
