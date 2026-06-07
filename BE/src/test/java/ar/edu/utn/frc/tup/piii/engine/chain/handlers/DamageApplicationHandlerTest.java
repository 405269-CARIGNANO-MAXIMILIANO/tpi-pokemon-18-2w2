package ar.edu.utn.frc.tup.piii.engine.chain.handlers;

import ar.edu.utn.frc.tup.piii.engine.chain.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.chain.DamageModifier;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.DamageType;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.engine.model.card.Resistance;
import ar.edu.utn.frc.tup.piii.engine.model.card.Weakness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class DamageApplicationHandlerTest {

    private DamageApplicationHandler handler;

    @BeforeEach
    void setUp() {
        handler = new DamageApplicationHandler();
    }

    @Test
    void baseDamage_appliedAsCounters() {
        PokemonCard attacker = pokemon("p-1", CardType.FIRE, null, null);
        PokemonCard defender = pokemon("p-2", CardType.GRASS, null, null);
        AttackContext ctx = context(attacker, defender, 30);

        AttackContext result = handler.handle(ctx);

        assertThat(result.getDamage()).isEqualByComparingTo(BigDecimal.valueOf(30));
        assertThat(defender.getDamageCounters()).isEqualTo(3);
    }

    @Test
    void weakness_doublesBaseDamage() {
        // Fire attacks Water-weak Pokemon → 30 × 2 = 60
        PokemonCard attacker = pokemon("p-1", CardType.FIRE, null, null);
        PokemonCard defender = pokemon("p-2", CardType.WATER, new Weakness(CardType.FIRE, "×2"), null);
        AttackContext ctx = context(attacker, defender, 30);

        AttackContext result = handler.handle(ctx);

        assertThat(result.getDamage()).isEqualByComparingTo(BigDecimal.valueOf(60));
        assertThat(defender.getDamageCounters()).isEqualTo(6);
    }

    @Test
    void resistance_subtracts20() {
        // Fire attacks Fighting-resistant-to-Fire Pokemon → 40 - 20 = 20
        PokemonCard attacker = pokemon("p-1", CardType.FIRE, null, null);
        PokemonCard defender = pokemon("p-2", CardType.FIGHTING, null, new Resistance(CardType.FIRE, "-20"));
        AttackContext ctx = context(attacker, defender, 40);

        AttackContext result = handler.handle(ctx);

        assertThat(result.getDamage()).isEqualByComparingTo(BigDecimal.valueOf(20));
        assertThat(defender.getDamageCounters()).isEqualTo(2);
    }

    @Test
    void weaknessAndResistance_combined() {
        // 30 × 2 (weakness) = 60, then 60 - 20 (resistance) = 40
        PokemonCard attacker = pokemon("p-1", CardType.FIRE, null, null);
        Weakness weakness    = new Weakness(CardType.FIRE, "×2");
        Resistance resistance = new Resistance(CardType.FIRE, "-20");
        PokemonCard defender = pokemon("p-2", CardType.PSYCHIC, weakness, resistance);
        AttackContext ctx = context(attacker, defender, 30);

        AttackContext result = handler.handle(ctx);

        assertThat(result.getDamage()).isEqualByComparingTo(BigDecimal.valueOf(40));
    }

    @Test
    void zeroDamageAttack_skipCalculation_noCounters() {
        PokemonCard attacker = pokemon("p-1", CardType.FIRE, null, null);
        PokemonCard defender = pokemon("p-2", CardType.GRASS, null, null);
        AttackContext ctx = context(attacker, defender, 0);

        AttackContext result = handler.handle(ctx);

        assertThat(result.getDamage()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(defender.getDamageCounters()).isZero();
    }

    @Test
    void resistanceNeverBelowZero() {
        // 10 damage - 20 resistance = 0 (not negative)
        PokemonCard attacker = pokemon("p-1", CardType.FIRE, null, null);
        PokemonCard defender = pokemon("p-2", CardType.GRASS, null, new Resistance(CardType.FIRE, "-20"));
        AttackContext ctx = context(attacker, defender, 10);

        AttackContext result = handler.handle(ctx);

        assertThat(result.getDamage()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(defender.getDamageCounters()).isZero();
    }

    @Test
    void attackerModifier_appliedBeforeWeakness() {
        // base 30 + flat 10 = 40, then ×2 weakness = 80
        PokemonCard attacker = pokemon("p-1", CardType.FIRE, null, null);
        PokemonCard defender = pokemon("p-2", CardType.WATER, new Weakness(CardType.FIRE, "×2"), null);
        DamageModifier buff = DamageModifier.flat(10);
        AttackContext ctx = AttackContext.builder()
            .attacker(attacker)
            .defender(defender)
            .attack(attack("Flamethrower", 30))
            .build()
            .withModifier(buff);

        AttackContext result = handler.handle(ctx);

        assertThat(result.getDamage()).isEqualByComparingTo(BigDecimal.valueOf(80));
    }

    @Test
    void defenderModifier_appliedAfterResistance() {
        // base 60 - 20 resistance = 40 + defender flat -10 = 30
        PokemonCard attacker = pokemon("p-1", CardType.FIRE, null, null);
        PokemonCard defender = pokemon("p-2", CardType.FIGHTING, null, new Resistance(CardType.FIRE, "-20"));
        DamageModifier defenderMod = new DamageModifier() {
            @Override
            public BigDecimal apply(BigDecimal dmg) { return dmg.subtract(BigDecimal.TEN); }
            @Override
            public DamageModifier.ModifierTarget getTarget() { return DamageModifier.ModifierTarget.DEFENDER; }
        };
        AttackContext ctx = AttackContext.builder()
            .attacker(attacker)
            .defender(defender)
            .attack(attack("Flamethrower", 60))
            .build()
            .withModifier(defenderMod);

        AttackContext result = handler.handle(ctx);

        assertThat(result.getDamage()).isEqualByComparingTo(BigDecimal.valueOf(30));
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private PokemonCard pokemon(String id, CardType type, Weakness weakness, Resistance resistance) {
        return new PokemonCard(
            id, "Pokemon-" + id, type, List.of(), false,
            120, List.of(), weakness, resistance, PokemonStage.BASIC);
    }

    private Attack attack(String name, int damage) {
        Map<EnergyType, Integer> cost = new EnumMap<>(EnergyType.class);
        cost.put(EnergyType.FIRE, 1);
        return new Attack(name, damage, cost, null, List.of(), DamageType.NORMAL);
    }

    private AttackContext context(PokemonCard attacker, PokemonCard defender, int baseDamage) {
        return AttackContext.builder()
            .attacker(attacker)
            .defender(defender)
            .attack(attack("Ember", baseDamage))
            .build();
    }
}
