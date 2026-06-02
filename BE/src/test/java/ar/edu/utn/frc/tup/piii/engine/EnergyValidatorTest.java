package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnergyValidatorTest {

    private final EnergyValidator validator = new EnergyValidator();

    @Test
    void exactMatch_shouldReturnTrue() {
        PokemonCard pokemon = withEnergies(energy(EnergyType.FIRE), energy(EnergyType.FIRE));
        Attack attack = withCost(CardType.FIRE, CardType.FIRE);
        assertTrue(validator.hasEnoughEnergy(pokemon, attack));
    }

    @Test
    void notEnoughEnergy_shouldReturnFalse() {
        PokemonCard pokemon = withEnergies(energy(EnergyType.FIRE));
        Attack attack = withCost(CardType.FIRE, CardType.FIRE);
        assertFalse(validator.hasEnoughEnergy(pokemon, attack));
    }

    @Test
    void rainbowEnergy_shouldCoverAnyType() {
        PokemonCard pokemon = withEnergies(rainbow(), energy(EnergyType.WATER));
        Attack attack = withCost(CardType.FIRE, CardType.WATER);
        assertTrue(validator.hasEnoughEnergy(pokemon, attack));
    }

    @Test
    void dualEnergy_shouldCoverEitherType() {
        PokemonCard pokemon = withEnergies(dual(EnergyType.FIRE, EnergyType.WATER));
        assertTrue(validator.hasEnoughEnergy(pokemon, withCost(CardType.FIRE)));
        assertTrue(validator.hasEnoughEnergy(pokemon, withCost(CardType.WATER)));
    }

    @Test
    void dualEnergy_shouldNotCoverBothTypesAtOnce() {
        PokemonCard pokemon = withEnergies(dual(EnergyType.FIRE, EnergyType.WATER));
        Attack attack = withCost(CardType.FIRE, CardType.WATER);
        assertFalse(validator.hasEnoughEnergy(pokemon, attack));
    }

    @Test
    void colorlessCost_shouldBeMetByAnyEnergy() {
        PokemonCard pokemon = withEnergies(energy(EnergyType.GRASS));
        Attack attack = withCost(CardType.COLORLESS);
        assertTrue(validator.hasEnoughEnergy(pokemon, attack));
    }

    @Test
    void mixedCost_typedPlusColorless() {
        PokemonCard pokemon = withEnergies(energy(EnergyType.FIRE), energy(EnergyType.WATER));
        Attack attack = withCost(CardType.FIRE, CardType.COLORLESS);
        assertTrue(validator.hasEnoughEnergy(pokemon, attack));
    }

    @Test
    void rainbowShouldBePreservedForTypedCosts() {
        // FIRE energy pays the FIRE cost; Rainbow pays the PSYCHIC cost
        PokemonCard pokemon = withEnergies(energy(EnergyType.FIRE), rainbow());
        Attack attack = withCost(CardType.FIRE, CardType.PSYCHIC);
        assertTrue(validator.hasEnoughEnergy(pokemon, attack));
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private EnergyCard energy(EnergyType type) {
        return new EnergyCard("id-" + type, type.name(), List.of(), false,
                type, List.of(type), true);
    }

    private EnergyCard rainbow() {
        List<EnergyType> all = Arrays.asList(EnergyType.values());
        return new EnergyCard("id-rainbow", "Rainbow Energy", List.of(), false,
                EnergyType.COLORLESS, all, false);
    }

    private EnergyCard dual(EnergyType primary, EnergyType secondary) {
        return new EnergyCard("id-dual", "Dual Energy", List.of(), false,
                primary, List.of(primary, secondary), false);
    }

    private PokemonCard withEnergies(EnergyCard... energies) {
        PokemonCard pokemon = new PokemonCard(
                "pokemon-id", "Test Pokemon", CardType.COLORLESS, List.of(), false,
                100, List.of(), null, null, PokemonStage.BASIC);
        for (EnergyCard e : energies) {
            pokemon.attachEnergy(e);
        }
        return pokemon;
    }

    private Attack withCost(CardType... types) {
        return new Attack("Test Attack", "desc", "10", Arrays.asList(types));
    }
}
