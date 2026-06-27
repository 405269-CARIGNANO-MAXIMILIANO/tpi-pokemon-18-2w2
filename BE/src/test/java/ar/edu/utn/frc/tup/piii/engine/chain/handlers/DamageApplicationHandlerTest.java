package ar.edu.utn.frc.tup.piii.engine.chain.handlers;

import ar.edu.utn.frc.tup.piii.engine.chain.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.chain.DamageModifier;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.engine.model.card.Resistance;
import ar.edu.utn.frc.tup.piii.engine.model.card.Weakness;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.DamageTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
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
        handler = new DamageApplicationHandler(new ar.edu.utn.frc.tup.piii.engine.DamageCalculator());
    }

    @Test
    void baseDamage_appliedAsCounters() {
        PokemonCard attacker = pokemon("p-1", CardTypeEnum.FIRE, null, null);
        PokemonCard defender = pokemon("p-2", CardTypeEnum.GRASS, null, null);
        AttackContext ctx = context(attacker, defender, 30);

        AttackContext result = handler.handle(ctx);

        assertThat(result.getDamage()).isEqualByComparingTo(BigDecimal.valueOf(30));
        assertThat(defender.getDamageCounters()).isEqualTo(3);
    }

    @Test
    void weakness_doublesBaseDamage() {
        PokemonCard attacker = pokemon("p-1", CardTypeEnum.FIRE, null, null);
        PokemonCard defender = pokemon("p-2", CardTypeEnum.WATER, new Weakness(CardTypeEnum.FIRE, "×2"), null);
        AttackContext ctx = context(attacker, defender, 30);

        AttackContext result = handler.handle(ctx);

        assertThat(result.getDamage()).isEqualByComparingTo(BigDecimal.valueOf(60));
        assertThat(defender.getDamageCounters()).isEqualTo(6);
    }

    @Test
    void resistance_subtracts20() {
        PokemonCard attacker = pokemon("p-1", CardTypeEnum.FIRE, null, null);
        PokemonCard defender = pokemon("p-2", CardTypeEnum.FIGHTING, null, new Resistance(CardTypeEnum.FIRE, "-20"));
        AttackContext ctx = context(attacker, defender, 40);

        AttackContext result = handler.handle(ctx);

        assertThat(result.getDamage()).isEqualByComparingTo(BigDecimal.valueOf(20));
        assertThat(defender.getDamageCounters()).isEqualTo(2);
    }

    @Test
    void weaknessAndResistance_combined() {
        PokemonCard attacker = pokemon("p-1", CardTypeEnum.FIRE, null, null);
        Weakness weakness    = new Weakness(CardTypeEnum.FIRE, "×2");
        Resistance resistance = new Resistance(CardTypeEnum.FIRE, "-20");
        PokemonCard defender = pokemon("p-2", CardTypeEnum.PSYCHIC, weakness, resistance);
        AttackContext ctx = context(attacker, defender, 30);

        AttackContext result = handler.handle(ctx);

        assertThat(result.getDamage()).isEqualByComparingTo(BigDecimal.valueOf(40));
    }

    @Test
    void zeroDamageAttack_skipCalculation_noCounters() {
        PokemonCard attacker = pokemon("p-1", CardTypeEnum.FIRE, null, null);
        PokemonCard defender = pokemon("p-2", CardTypeEnum.GRASS, null, null);
        AttackContext ctx = context(attacker, defender, 0);

        AttackContext result = handler.handle(ctx);

        assertThat(result.getDamage()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(defender.getDamageCounters()).isZero();
    }

    @Test
    void resistanceNeverBelowZero() {
        PokemonCard attacker = pokemon("p-1", CardTypeEnum.FIRE, null, null);
        PokemonCard defender = pokemon("p-2", CardTypeEnum.GRASS, null, new Resistance(CardTypeEnum.FIRE, "-20"));
        AttackContext ctx = context(attacker, defender, 10);

        AttackContext result = handler.handle(ctx);

        assertThat(result.getDamage()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(defender.getDamageCounters()).isZero();
    }

    @Test
    void attackerModifier_appliedBeforeWeakness() {
        PokemonCard attacker = pokemon("p-1", CardTypeEnum.FIRE, null, null);
        PokemonCard defender = pokemon("p-2", CardTypeEnum.WATER, new Weakness(CardTypeEnum.FIRE, "×2"), null);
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
        PokemonCard attacker = pokemon("p-1", CardTypeEnum.FIRE, null, null);
        PokemonCard defender = pokemon("p-2", CardTypeEnum.FIGHTING, null, new Resistance(CardTypeEnum.FIRE, "-20"));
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

    private PokemonCard pokemon(String id, CardTypeEnum type, Weakness weakness, Resistance resistance) {
        return new PokemonCard(
            id, "Pokemon-" + id, type, List.of(), false,
            120, List.of(), weakness, resistance, PokemonStage.BASIC);
    }

    private Attack attack(String name, int damage) {
        Map<EnergyTypeEnum, Integer> cost = new EnumMap<>(EnergyTypeEnum.class);
        cost.put(EnergyTypeEnum.FIRE, 1);
        return new Attack(name, damage, cost, null, List.of(), DamageTypeEnum.NORMAL);
    }

    private AttackContext context(PokemonCard attacker, PokemonCard defender, int baseDamage) {
        return AttackContext.builder()
            .attacker(attacker)
            .defender(defender)
            .attack(attack("Ember", baseDamage))
            .build();
    }
}
