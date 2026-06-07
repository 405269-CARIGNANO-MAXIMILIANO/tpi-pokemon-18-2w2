package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.DamageTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnergyValidatorTest {

    private final EnergyValidator validator = new EnergyValidator();

    @Test
    void exactMatch_shouldReturnTrue() {
        PokemonCard pokemon = withEnergies(energy(EnergyTypeEnum.FIRE), energy(EnergyTypeEnum.FIRE));
        Attack attack = withCost(EnergyTypeEnum.FIRE, EnergyTypeEnum.FIRE);
        assertTrue(validator.hasEnoughEnergy(pokemon, attack));
    }

    @Test
    void notEnoughEnergy_shouldReturnFalse() {
        PokemonCard pokemon = withEnergies(energy(EnergyTypeEnum.FIRE));
        Attack attack = withCost(EnergyTypeEnum.FIRE, EnergyTypeEnum.FIRE);
        assertFalse(validator.hasEnoughEnergy(pokemon, attack));
    }

    @Test
    void rainbowEnergy_shouldCoverAnyType() {
        PokemonCard pokemon = withEnergies(rainbow(), energy(EnergyTypeEnum.WATER));
        Attack attack = withCost(EnergyTypeEnum.FIRE, EnergyTypeEnum.WATER);
        assertTrue(validator.hasEnoughEnergy(pokemon, attack));
    }

    @Test
    void dualEnergy_shouldCoverEitherType() {
        PokemonCard pokemon = withEnergies(dual(EnergyTypeEnum.FIRE, EnergyTypeEnum.WATER));
        assertTrue(validator.hasEnoughEnergy(pokemon, withCost(EnergyTypeEnum.FIRE)));
        assertTrue(validator.hasEnoughEnergy(pokemon, withCost(EnergyTypeEnum.WATER)));
    }

    @Test
    void dualEnergy_shouldNotCoverBothTypesAtOnce() {
        PokemonCard pokemon = withEnergies(dual(EnergyTypeEnum.FIRE, EnergyTypeEnum.WATER));
        Attack attack = withCost(EnergyTypeEnum.FIRE, EnergyTypeEnum.WATER);
        assertFalse(validator.hasEnoughEnergy(pokemon, attack));
    }

    @Test
    void colorlessCost_shouldBeMetByAnyEnergy() {
        PokemonCard pokemon = withEnergies(energy(EnergyTypeEnum.GRASS));
        Attack attack = withCost(EnergyTypeEnum.COLORLESS);
        assertTrue(validator.hasEnoughEnergy(pokemon, attack));
    }

    @Test
    void mixedCost_typedPlusColorless() {
        PokemonCard pokemon = withEnergies(energy(EnergyTypeEnum.FIRE), energy(EnergyTypeEnum.WATER));
        Attack attack = withCost(EnergyTypeEnum.FIRE, EnergyTypeEnum.COLORLESS);
        assertTrue(validator.hasEnoughEnergy(pokemon, attack));
    }

    @Test
    void rainbowShouldBePreservedForTypedCosts() {
        PokemonCard pokemon = withEnergies(energy(EnergyTypeEnum.FIRE), rainbow());
        Attack attack = withCost(EnergyTypeEnum.FIRE, EnergyTypeEnum.PSYCHIC);
        assertTrue(validator.hasEnoughEnergy(pokemon, attack));
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private EnergyCard energy(EnergyTypeEnum type) {
        return new EnergyCard("id-" + type, type.name(), List.of(), false,
                type, List.of(type), true);
    }

    private EnergyCard rainbow() {
        List<EnergyTypeEnum> all = Arrays.asList(EnergyTypeEnum.values());
        return new EnergyCard("id-rainbow", "Rainbow Energy", List.of(), false,
                EnergyTypeEnum.COLORLESS, all, false);
    }

    private EnergyCard dual(EnergyTypeEnum primary, EnergyTypeEnum secondary) {
        return new EnergyCard("id-dual", "Dual Energy", List.of(), false,
                primary, List.of(primary, secondary), false);
    }

    private PokemonCard withEnergies(EnergyCard... energies) {
        PokemonCard pokemon = new PokemonCard(
                "pokemon-id", "Test Pokemon", CardTypeEnum.COLORLESS, List.of(), false,
                100, List.of(), null, null, PokemonStage.BASIC);
        for (EnergyCard e : energies) {
            pokemon.attachEnergy(e);
        }
        return pokemon;
    }

    private Attack withCost(EnergyTypeEnum... types) {
        Map<EnergyTypeEnum, Integer> cost = new EnumMap<>(EnergyTypeEnum.class);
        for (EnergyTypeEnum type : types) {
            cost.merge(type, 1, Integer::sum);
        }
        return new Attack("Test Attack", 10, cost, null, List.of(), DamageTypeEnum.NORMAL);
    }
}
