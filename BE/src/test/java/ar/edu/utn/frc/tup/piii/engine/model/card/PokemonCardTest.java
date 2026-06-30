package ar.edu.utn.frc.tup.piii.engine.model.card;

import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TrainerTypeEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PokemonCardTest {

    private PokemonCard pikachu;
    private EnergyCard energyCard;
    private TrainerCard toolCard;

    @BeforeEach
    void setUp() {
        pikachu = new PokemonCard("p1", "Pikachu", CardTypeEnum.LIGHTNING,
                List.of(), false, 60, List.of(), null, null, PokemonStage.BASIC);
        energyCard = new EnergyCard("e1", "Lightning Energy", List.of(), false,
                EnergyTypeEnum.LIGHTNING, List.of(EnergyTypeEnum.LIGHTNING), true);
        toolCard = new TrainerCard("t1", "Choice Band", List.of(), false,
                TrainerTypeEnum.TOOL, "Boost damage", false);
    }

    @Test
    void constructor_InvalidHp_ShouldThrow() {
        assertThrows(IllegalArgumentException.class, () ->
                new PokemonCard("id", "Mon", CardTypeEnum.FIRE, List.of(), false,
                        0, List.of(), null, null, PokemonStage.BASIC));
    }

    @Test
    void getEffectiveHp_NoDamage_ShouldReturnFullHp() {
        assertEquals(60, pikachu.getEffectiveHp());
    }

    @Test
    void getEffectiveHp_WithDamage_ShouldDeductCounters() {
        pikachu.addDamageCounters(3); // 30 damage
        assertEquals(30, pikachu.getEffectiveHp());
    }

    @Test
    void getEffectiveHp_ExceedsHp_ShouldReturnZero() {
        pikachu.addDamageCounters(10); // 100 damage > 60 HP
        assertEquals(0, pikachu.getEffectiveHp());
    }

    @Test
    void removeDamageCounters_ShouldDecrease() {
        pikachu.addDamageCounters(5);
        pikachu.removeDamageCounters(2);
        assertEquals(3, pikachu.getDamageCounters());
    }

    @Test
    void removeDamageCounters_BelowZero_ShouldClampAt0() {
        pikachu.removeDamageCounters(100);
        assertEquals(0, pikachu.getDamageCounters());
    }

    @Test
    void attachEnergy_ShouldAddToList() {
        pikachu.attachEnergy(energyCard);
        assertEquals(1, pikachu.getAttachedEnergies().size());
        assertTrue(pikachu.getAttachedEnergies().contains(energyCard));
    }

    @Test
    void detachEnergies_ShouldRemoveFromList() {
        pikachu.attachEnergy(energyCard);
        List<EnergyCard> removed = pikachu.detachEnergies(1);
        assertEquals(1, removed.size());
        assertEquals(0, pikachu.getAttachedEnergies().size());
    }

    @Test
    void detachEnergies_MoreThanAttached_ShouldRemoveAll() {
        pikachu.attachEnergy(energyCard);
        List<EnergyCard> removed = pikachu.detachEnergies(10);
        assertEquals(1, removed.size());
    }

    @Test
    void detachEnergies_ZeroCount_ShouldReturnEmpty() {
        pikachu.attachEnergy(energyCard);
        List<EnergyCard> removed = pikachu.detachEnergies(0);
        assertTrue(removed.isEmpty());
        assertEquals(1, pikachu.getAttachedEnergies().size());
    }

    @Test
    void detachSpecificEnergy_ShouldRemoveOnlyThat() {
        EnergyCard e2 = new EnergyCard("e2", "Fire Energy", List.of(), false,
                EnergyTypeEnum.FIRE, List.of(EnergyTypeEnum.FIRE), true);
        pikachu.attachEnergy(energyCard);
        pikachu.attachEnergy(e2);
        assertTrue(pikachu.detachSpecificEnergy(energyCard));
        assertEquals(1, pikachu.getAttachedEnergies().size());
        assertEquals(e2, pikachu.getAttachedEnergies().get(0));
    }

    @Test
    void detachSpecificEnergy_NotAttached_ShouldReturnFalse() {
        assertFalse(pikachu.detachSpecificEnergy(energyCard));
    }

    @Test
    void equipTool_ShouldSucceedWhenNoTool() {
        assertTrue(pikachu.equipTool(toolCard));
        assertEquals(toolCard, pikachu.getEquippedTool());
    }

    @Test
    void equipTool_WhenAlreadyEquipped_ShouldReturnFalse() {
        pikachu.equipTool(toolCard);
        TrainerCard tool2 = new TrainerCard("t2", "Muscle Band", List.of(), false,
                TrainerTypeEnum.TOOL, "More damage", false);
        assertFalse(pikachu.equipTool(tool2));
        assertEquals(toolCard, pikachu.getEquippedTool()); // old tool still on
    }

    @Test
    void detachTool_ShouldReturnAndClearTool() {
        pikachu.equipTool(toolCard);
        TrainerCard removed = pikachu.detachTool();
        assertEquals(toolCard, removed);
        assertNull(pikachu.getEquippedTool());
    }

    @Test
    void detachTool_WhenNoTool_ShouldReturnNull() {
        assertNull(pikachu.detachTool());
    }

    @Test
    void setRetreatCost_NegativeValue_ShouldClampAt0() {
        pikachu.setRetreatCost(-5);
        assertEquals(0, pikachu.getRetreatCost());
    }

    @Test
    void setRetreatCost_PositiveValue_ShouldSet() {
        pikachu.setRetreatCost(2);
        assertEquals(2, pikachu.getRetreatCost());
    }

    @Test
    void exConstructor_ShouldSetExFlag() {
        PokemonCard ex = new PokemonCard("ex1", "ExMon", CardTypeEnum.WATER,
                List.of(), false, 100, List.of(), null, null, PokemonStage.BASIC, true, false);
        assertTrue(ex.isEx());
        assertFalse(ex.isMega());
    }

    @Test
    void megaConstructor_ShouldSetMegaFlag() {
        PokemonCard mega = new PokemonCard("m1", "MegaMon", CardTypeEnum.FIRE,
                List.of(), false, 220, List.of(), null, null, PokemonStage.BASIC, false, true);
        assertTrue(mega.isMega());
    }

    @Test
    void setEvolvesFrom_ShouldUpdate() {
        pikachu.setEvolvesFrom("Raichu");
        assertEquals("Raichu", pikachu.getEvolvesFrom());
    }

    @Test
    void setPreviousEvolution_ShouldUpdate() {
        PokemonCard prev = new PokemonCard("p0", "Pichu", CardTypeEnum.LIGHTNING,
                List.of(), false, 30, List.of(), null, null, PokemonStage.BASIC);
        pikachu.setPreviousEvolution(prev);
        assertEquals(prev, pikachu.getPreviousEvolution());
    }
}
