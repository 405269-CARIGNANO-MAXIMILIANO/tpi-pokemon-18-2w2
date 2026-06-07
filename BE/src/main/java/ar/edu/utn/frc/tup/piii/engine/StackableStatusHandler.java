package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.model.StackableStatus;
import ar.edu.utn.frc.tup.piii.engine.model.StatusEffect;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * PTCG-49: Handles stackable status effects (BURNED, POISONED).
 * These can coexist with any other status effect, including each other.
 */
@Component
@Slf4j
public class StackableStatusHandler {

    /**
     * Returns true if newEffect can stack with whatever the pokemon already has.
     * BURNED and POISONED can always coexist with any other effect.
     */
    public boolean canStackWith(StatusEffect existing, StatusEffect newEffect) {
        return StackableStatus.isStackable(newEffect);
    }

    /**
     * Applies a stackable effect. Returns false if the pokemon already has it.
     */
    public boolean applyStackableEffect(PokemonCard pokemon, StatusEffect effect) {
        if (!StackableStatus.isStackable(effect)) {
            throw new IllegalArgumentException(
                    effect + " no es stackeable. Usá applyExclusiveStatus().");
        }

        StackableStatus stackable = toStackable(effect);

        if (pokemon.getStackableStatuses().contains(stackable)) {
            log.debug("{} ya tiene {}. Sin duplicado.", pokemon.getName(), effect);
            return false;
        }

        pokemon.getStackableStatuses().add(stackable);
        log.info("{}: {} aplicado (stackeables activos: {})",
                pokemon.getName(), effect, pokemon.getStackableStatuses());
        return true;
    }

    /**
     * Removes one stackable effect without affecting the other.
     */
    public boolean removeStackableEffect(PokemonCard pokemon, StatusEffect effect) {
        StackableStatus stackable = toStackable(effect);
        boolean removed = pokemon.getStackableStatuses().remove(stackable);
        if (removed) {
            log.debug("{}: {} removido. Restantes: {}",
                    pokemon.getName(), effect, pokemon.getStackableStatuses());
        }
        return removed;
    }

    public List<StackableStatus> getStackedEffects(PokemonCard pokemon) {
        return List.copyOf(pokemon.getStackableStatuses());
    }

    public boolean hasBurned(PokemonCard pokemon) {
        return pokemon.getStackableStatuses().contains(StackableStatus.BURNED);
    }

    public boolean hasPoisoned(PokemonCard pokemon) {
        return pokemon.getStackableStatuses().contains(StackableStatus.POISONED);
    }

    private StackableStatus toStackable(StatusEffect effect) {
        return switch (effect) {
            case BURNED   -> StackableStatus.BURNED;
            case POISONED -> StackableStatus.POISONED;
            default -> throw new IllegalArgumentException(effect + " no es stackeable");
        };
    }
}
