package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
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

    public Map<EnergyTypeEnum, Integer> getRequiredEnergyTypes(Attack attack) {
        return attack.getEnergyCost();
    }

    public Map<EnergyTypeEnum, Integer> getCurrentEnergyTypes(PokemonCard pokemon) {
        Map<EnergyTypeEnum, Integer> available = new EnumMap<>(EnergyTypeEnum.class);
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
        Map<EnergyTypeEnum, Integer> cost = attack.getEnergyCost();

        for (Map.Entry<EnergyTypeEnum, Integer> entry : cost.entrySet()) {
            if (entry.getKey() == EnergyTypeEnum.COLORLESS) continue;
            for (int i = 0; i < entry.getValue(); i++) {
                EnergyCard match = findBestMatch(pool, entry.getKey());
                if (match == null) return false;
                pool.remove(match);
            }
        }

        int colorlessCost = cost.getOrDefault(EnergyTypeEnum.COLORLESS, 0);
        return pool.size() >= colorlessCost;
    }

    /**
     * Consumes the energy cost of an attack from the Pokémon's attached energies,
     * using the same priority logic as {@link #canPayEnergyCost}.
     * Caller is responsible for discarding the returned cards.
     *
     * @return the energy cards that were detached, or an empty list if cost was 0
     */
    public List<EnergyCard> consumeEnergyCost(PokemonCard pokemon, Attack attack) {
        List<EnergyCard> pool = new ArrayList<>(pokemon.getAttachedEnergies());
        List<EnergyCard> consumed = new ArrayList<>();
        Map<EnergyTypeEnum, Integer> cost = attack.getEnergyCost();

        // Pay typed costs first
        for (Map.Entry<EnergyTypeEnum, Integer> entry : cost.entrySet()) {
            if (entry.getKey() == EnergyTypeEnum.COLORLESS) continue;
            for (int i = 0; i < entry.getValue(); i++) {
                EnergyCard match = findBestMatch(pool, entry.getKey());
                if (match != null) {
                    pool.remove(match);
                    consumed.add(match);
                }
            }
        }

        // Pay COLORLESS with whatever remains
        int colorlessCost = cost.getOrDefault(EnergyTypeEnum.COLORLESS, 0);
        for (int i = 0; i < colorlessCost && !pool.isEmpty(); i++) {
            EnergyCard any = pool.remove(0);
            consumed.add(any);
        }

        consumed.forEach(pokemon::detachSpecificEnergy);
        return consumed;
    }

    /**
     * Finds the best energy card to pay a typed cost.
     * Priority: exact (provides only 1 type) > dual (provides 2) > rainbow (provides 3+).
     * Using more specific cards first preserves versatile ones for types with fewer options.
     */
    private EnergyCard findBestMatch(List<EnergyCard> pool, EnergyTypeEnum required) {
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
