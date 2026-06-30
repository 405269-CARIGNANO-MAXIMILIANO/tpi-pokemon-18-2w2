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
import static org.junit.jupiter.api.Assertions.assertEquals;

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

    @Test
    void getRequiredEnergyTypes_shouldReturnAttackCost() {
        Attack attack = withCost(EnergyTypeEnum.FIRE, EnergyTypeEnum.COLORLESS);
        Map<EnergyTypeEnum, Integer> req = validator.getRequiredEnergyTypes(attack);
        assertEquals(2, req.size());
        assertEquals(1, req.get(EnergyTypeEnum.FIRE));
        assertEquals(1, req.get(EnergyTypeEnum.COLORLESS));
    }

    @Test
    void getCurrentEnergyTypes_shouldReturnAttachedEnergiesCount() {
        PokemonCard pokemon = withEnergies(energy(EnergyTypeEnum.FIRE), energy(EnergyTypeEnum.FIRE), energy(EnergyTypeEnum.WATER));
        Map<EnergyTypeEnum, Integer> current = validator.getCurrentEnergyTypes(pokemon);
        assertEquals(2, current.size());
        assertEquals(2, current.get(EnergyTypeEnum.FIRE));
        assertEquals(1, current.get(EnergyTypeEnum.WATER));
    }

    @Test
    void consumeEnergyCost_shouldDetachUsedEnergiesAndReturnThem() {
        EnergyCard fire1 = energy(EnergyTypeEnum.FIRE);
        EnergyCard water1 = energy(EnergyTypeEnum.WATER);
        EnergyCard grass1 = energy(EnergyTypeEnum.GRASS);
        PokemonCard pokemon = withEnergies(fire1, water1, grass1);
        Attack attack = withCost(EnergyTypeEnum.FIRE, EnergyTypeEnum.COLORLESS);

        List<EnergyCard> consumed = validator.consumeEnergyCost(pokemon, attack);

        // Cost is 1 Fire and 1 Colorless.
        // It should consume fire1 and one of the other remaining energies (water1 or grass1).
        assertEquals(2, consumed.size());
        assertTrue(consumed.contains(fire1));
        // Remaining in pokemon should be exactly 1 card
        assertEquals(1, pokemon.getAttachedEnergies().size());
        // The one consumed from colorless should be water1 (the first remaining card in pool was water1)
        assertTrue(consumed.contains(water1));
        assertFalse(consumed.contains(grass1));
        assertTrue(pokemon.getAttachedEnergies().contains(grass1));
    }

    @Test
    void consumeEnergyCost_typedCostUnmet_shouldNotConsumeThatType() {
        EnergyCard water1 = energy(EnergyTypeEnum.WATER);
        PokemonCard pokemon = withEnergies(water1);
        // Cost is Fire (which we don't have) and Colorless (which we can meet with water1)
        Attack attack = withCost(EnergyTypeEnum.FIRE, EnergyTypeEnum.COLORLESS);

        List<EnergyCard> consumed = validator.consumeEnergyCost(pokemon, attack);
        // Since fire is not found, we only pay the colorless cost with water1
        assertEquals(1, consumed.size());
        assertTrue(consumed.contains(water1));
        assertEquals(0, pokemon.getAttachedEnergies().size());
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
