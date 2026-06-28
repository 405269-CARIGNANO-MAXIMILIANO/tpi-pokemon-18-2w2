package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.chain.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.chain.DamageModifier;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.engine.model.card.Resistance;
import ar.edu.utn.frc.tup.piii.engine.model.card.Weakness;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.DamageTypeEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DamageCalculatorTest {

    private DamageCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new DamageCalculator();
    }

    @Test
    void zeroDamageAttack_returnsZeroRegardlessOfWeakness() {
        PokemonCard attacker = pokemon("A", CardTypeEnum.FIRE, null, null);
        PokemonCard defender = pokemon("D", CardTypeEnum.GRASS,
                new Weakness(CardTypeEnum.FIRE, "×2"), null);
        AttackContext ctx = ctx(attacker, defender, attack("Splash", 0));

        assertEquals(BigDecimal.ZERO, calculator.calculate(ctx));
    }

    @Test
    void noWeaknessNoResistanceNoModifiers_returnsBase() {
        PokemonCard attacker = pokemon("A", CardTypeEnum.FIRE, null, null);
        PokemonCard defender = pokemon("D", CardTypeEnum.WATER, null, null);
        AttackContext ctx = ctx(attacker, defender, attack("Ember", 30));

        assertEquals(new BigDecimal("30"), calculator.calculate(ctx));
    }

    @Test
    void matchingWeakness_doublesDamage() {
        PokemonCard attacker = pokemon("A", CardTypeEnum.FIRE, null, null);
        PokemonCard defender = pokemon("D", CardTypeEnum.GRASS,
                new Weakness(CardTypeEnum.FIRE, "×2"), null);
        AttackContext ctx = ctx(attacker, defender, attack("Ember", 30));

        assertEquals(new BigDecimal("60"), calculator.calculate(ctx));
    }

    @Test
    void nonMatchingWeakness_noChange() {
        PokemonCard attacker = pokemon("A", CardTypeEnum.WATER, null, null);
        PokemonCard defender = pokemon("D", CardTypeEnum.GRASS,
                new Weakness(CardTypeEnum.FIRE, "×2"), null);
        AttackContext ctx = ctx(attacker, defender, attack("Bubble", 20));

        assertEquals(new BigDecimal("20"), calculator.calculate(ctx));
    }

    @Test
    void matchingResistance_subtractsTwenty() {
        PokemonCard attacker = pokemon("A", CardTypeEnum.FIGHTING, null, null);
        PokemonCard defender = pokemon("D", CardTypeEnum.COLORLESS,
                null, new Resistance(CardTypeEnum.FIGHTING, "-20"));
        AttackContext ctx = ctx(attacker, defender, attack("Punch", 60));

        assertEquals(new BigDecimal("40"), calculator.calculate(ctx));
    }

    @Test
    void nonMatchingResistance_noChange() {
        PokemonCard attacker = pokemon("A", CardTypeEnum.FIRE, null, null);
        PokemonCard defender = pokemon("D", CardTypeEnum.COLORLESS,
                null, new Resistance(CardTypeEnum.FIGHTING, "-20"));
        AttackContext ctx = ctx(attacker, defender, attack("Ember", 30));

        assertEquals(new BigDecimal("30"), calculator.calculate(ctx));
    }

    @Test
    void weaknessAndResistance_doubleMinusTwenty() {
        PokemonCard attacker = pokemon("A", CardTypeEnum.FIRE, null, null);
        PokemonCard defender = pokemon("D", CardTypeEnum.GRASS,
                new Weakness(CardTypeEnum.FIRE, "×2"),
                new Resistance(CardTypeEnum.FIRE, "-20"));
        AttackContext ctx = ctx(attacker, defender, attack("Ember", 30));

        // 30 × 2 = 60, 60 − 20 = 40
        assertEquals(new BigDecimal("40"), calculator.calculate(ctx));
    }

    @Test
    void resistanceClampedToZero_neverNegative() {
        PokemonCard attacker = pokemon("A", CardTypeEnum.FIGHTING, null, null);
        PokemonCard defender = pokemon("D", CardTypeEnum.COLORLESS,
                null, new Resistance(CardTypeEnum.FIGHTING, "-20"));
        AttackContext ctx = ctx(attacker, defender, attack("Slap", 10));

        // 10 − 20 = −10, clamped to 0
        assertEquals(BigDecimal.ZERO, calculator.calculate(ctx));
    }

    @Test
    void attackerModifier_addedBeforeWeakness() {
        PokemonCard attacker = pokemon("A", CardTypeEnum.FIRE, null, null);
        PokemonCard defender = pokemon("D", CardTypeEnum.GRASS,
                new Weakness(CardTypeEnum.FIRE, "×2"), null);
        DamageModifier plusTen = DamageModifier.flat(10);
        AttackContext ctx = ctx(attacker, defender, attack("Ember", 30))
                .withModifier(plusTen);

        // (30 + 10) × 2 = 80
        assertEquals(new BigDecimal("80"), calculator.calculate(ctx));
    }

    @Test
    void defenderModifier_appliedAfterResistance() {
        PokemonCard attacker = pokemon("A", CardTypeEnum.FIGHTING, null, null);
        PokemonCard defender = pokemon("D", CardTypeEnum.COLORLESS,
                null, new Resistance(CardTypeEnum.FIGHTING, "-20"));
        DamageModifier minusTen = new DamageModifier() {
            @Override
            public BigDecimal apply(BigDecimal dmg) { return dmg.subtract(BigDecimal.TEN); }
            @Override
            public ModifierTarget getTarget() { return ModifierTarget.DEFENDER; }
        };
        AttackContext ctx = ctx(attacker, defender, attack("Punch", 60)).withModifier(minusTen);

        // 60 − 20 (resist) = 40, 40 − 10 (def modifier) = 30
        assertEquals(new BigDecimal("30"), calculator.calculate(ctx));
    }

    @Test
    void damageCounters_dividesBy10() {
        assertEquals(4, calculator.damageCounters(new BigDecimal("40")));
        assertEquals(0, calculator.damageCounters(new BigDecimal("9")));
        assertEquals(10, calculator.damageCounters(new BigDecimal("100")));
    }

    // ── helpers ──────────────────────────────────────────────────

    private PokemonCard pokemon(String id, CardTypeEnum type, Weakness weakness, Resistance resistance) {
        return new PokemonCard(id, id, type, List.of(), false, 100, List.of(), weakness, resistance, PokemonStage.BASIC);
    }

    private Attack attack(String name, int damage) {
        return new Attack(name, damage, Map.of(), null, List.of(), DamageTypeEnum.NORMAL);
    }

    private AttackContext ctx(PokemonCard attacker, PokemonCard defender, Attack attack) {
        return AttackContext.builder()
                .attacker(attacker)
                .defender(defender)
                .attack(attack)
                .gameState(null)
                .build();
    }
}
