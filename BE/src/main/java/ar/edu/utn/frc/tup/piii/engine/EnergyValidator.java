package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class EnergyValidator {

    public boolean hasEnoughEnergy(PokemonCard pokemon, Attack attack) {
        return canPayEnergyCost(pokemon, attack);
    }

    public Map<EnergyType, Integer> getRequiredEnergyTypes(Attack attack) {
        Map<EnergyType, Integer> required = new EnumMap<>(EnergyType.class);
        for (CardType type : attack.getEnergyCost()) {
            required.merge(toEnergyType(type), 1, Integer::sum);
        }
        return required;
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

        List<CardType> typedCosts = attack.getEnergyCost().stream()
                .filter(e -> e != CardType.COLORLESS)
                .collect(Collectors.toList());

        List<CardType> colorlessCosts = attack.getEnergyCost().stream()
                .filter(e -> e == CardType.COLORLESS)
                .collect(Collectors.toList());

        for (CardType requiredType : typedCosts) {
            EnergyCard match = findBestMatch(pool, requiredType);
            if (match == null) return false;
            pool.remove(match);
        }

        return pool.size() >= colorlessCosts.size();
    }

    /**
     * Finds the best energy card to pay a typed cost.
     * Priority: exact (provides only 1 type) > dual (provides 2) > rainbow (provides 3+).
     * Using more specific cards first preserves versatile ones for types with fewer options.
     */
    private EnergyCard findBestMatch(List<EnergyCard> pool, CardType required) {
        EnergyType requiredType = toEnergyType(required);

        Optional<EnergyCard> exact = pool.stream()
                .filter(e -> e.getProvides().size() == 1 && e.getProvides().contains(requiredType))
                .findFirst();
        if (exact.isPresent()) return exact.get();

        Optional<EnergyCard> dual = pool.stream()
                .filter(e -> e.getProvides().size() == 2 && e.getProvides().contains(requiredType))
                .findFirst();
        if (dual.isPresent()) return dual.get();

        return pool.stream()
                .filter(e -> e.getProvides().size() >= 3 && e.getProvides().contains(requiredType))
                .findFirst()
                .orElse(null);
    }

    private EnergyType toEnergyType(CardType cardType) {
        return EnergyType.valueOf(cardType.name());
    }
}
