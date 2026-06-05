package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class EnergyValidator {

    public boolean hasEnoughEnergy(PokemonCard pokemon, Attack attack) {
        return canPayEnergyCost(pokemon, attack);
    }

    public Map<EnergyType, Integer> getRequiredEnergyTypes(Attack attack) {
        return attack.getEnergyCost();
    }

    public Map<EnergyType, Integer> getCurrentEnergyTypes(PokemonCard pokemon) {
        Map<EnergyType, Integer> available = new EnumMap<>(EnergyType.class);
        for (EnergyCard energy : pokemon.getAttachedEnergies()) {
            available.merge(energy.getEnergyType(), 1, Integer::sum);
        }
        return available;
    }

    /**
     * Validates energy by simulating consumption:
     * 1. Pay typed costs (non-COLORLESS) using exact > dual > rainbow priority
     *    to preserve versatile cards for harder-to-fill requirements.
     * 2. Pay COLORLESS costs with whatever remains (any energy qualifies).
     */
    public boolean canPayEnergyCost(PokemonCard pokemon, Attack attack) {
        List<EnergyCard> pool = new ArrayList<>(pokemon.getAttachedEnergies());
        Map<EnergyType, Integer> cost = attack.getEnergyCost();

        for (Map.Entry<EnergyType, Integer> entry : cost.entrySet()) {
            if (entry.getKey() == EnergyType.COLORLESS) continue;
            for (int i = 0; i < entry.getValue(); i++) {
                EnergyCard match = findBestMatch(pool, entry.getKey());
                if (match == null) return false;
                pool.remove(match);
            }
        }

        int colorlessCost = cost.getOrDefault(EnergyType.COLORLESS, 0);
        return pool.size() >= colorlessCost;
    }

    /**
     * Finds the best energy card to pay a typed cost.
     * Priority: exact (provides only 1 type) > dual (provides 2) > rainbow (provides 3+).
     * Using more specific cards first preserves versatile ones for types with fewer options.
     */
    private EnergyCard findBestMatch(List<EnergyCard> pool, EnergyType required) {
        Optional<EnergyCard> exact = pool.stream()
                .filter(e -> e.getProvides().size() == 1 && e.getProvides().contains(required))
                .findFirst();
        if (exact.isPresent()) return exact.get();

        Optional<EnergyCard> dual = pool.stream()
                .filter(e -> e.getProvides().size() == 2 && e.getProvides().contains(required))
                .findFirst();
        if (dual.isPresent()) return dual.get();

        return pool.stream()
                .filter(e -> e.getProvides().size() >= 3 && e.getProvides().contains(required))
                .findFirst()
                .orElse(null);
    }
}
