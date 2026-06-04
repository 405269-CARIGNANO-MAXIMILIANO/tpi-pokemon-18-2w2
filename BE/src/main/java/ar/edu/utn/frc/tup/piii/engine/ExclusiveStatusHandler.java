package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.model.StatusEffect;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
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

    private static final Set<StatusEffect> EXCLUSIVE_GROUP = Set.of(
            StatusEffect.ASLEEP,
            StatusEffect.CONFUSED,
            StatusEffect.PARALYZED
    );

    /**
     * Applies an exclusive status effect. Replaces any existing one from the group.
     * Returns false if the pokemon already has the same status (no-op).
     */
    public boolean applyExclusiveStatus(PokemonCard pokemon, StatusEffect newStatus) {
        if (!EXCLUSIVE_GROUP.contains(newStatus)) {
            throw new IllegalArgumentException(
                    newStatus + " no es un efecto exclusivo. Usá applyStackableEffect().");
        }

        StatusEffect current = pokemon.getPrimaryStatus();

        if (current == newStatus) {
            log.debug("{} ya tiene {}. Sin cambio.", pokemon.getName(), newStatus);
            return false;
        }

        if (current != StatusEffect.NONE) {
            log.info("{}: {} reemplazado por {}", pokemon.getName(), current, newStatus);
        }

        removeConflictingStatuses(pokemon, newStatus);
        pokemon.setPrimaryStatus(newStatus);
        return true;
    }

    /**
     * Clears the current exclusive effect if it conflicts with newStatus.
     */
    public void removeConflictingStatuses(PokemonCard pokemon, StatusEffect newStatus) {
        StatusEffect current = pokemon.getPrimaryStatus();
        if (EXCLUSIVE_GROUP.contains(current) && current != newStatus) {
            pokemon.setPrimaryStatus(StatusEffect.NONE);
            log.debug("{}: {} removido por conflicto con {}", pokemon.getName(), current, newStatus);
        }
    }

    /**
     * Returns which effects would be removed if newStatus is applied.
     */
    public Set<StatusEffect> getConflictingEffects(PokemonCard pokemon, StatusEffect newStatus) {
        Set<StatusEffect> conflicts = new HashSet<>();
        StatusEffect current = pokemon.getPrimaryStatus();
        if (EXCLUSIVE_GROUP.contains(current) && current != newStatus) {
            conflicts.add(current);
        }
        return conflicts;
    }

    public boolean isExclusive(StatusEffect effect) {
        return EXCLUSIVE_GROUP.contains(effect);
    }
}
