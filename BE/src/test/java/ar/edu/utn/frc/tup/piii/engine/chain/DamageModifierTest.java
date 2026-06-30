package ar.edu.utn.frc.tup.piii.engine.chain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class DamageModifierTest {

    @Test
    void weakness_doublesDamage() {
        DamageModifier mod = DamageModifier.weakness();
        assertThat(mod.apply(BigDecimal.valueOf(30))).isEqualByComparingTo(BigDecimal.valueOf(60));
    }

    @Test
    void weakness_zeroBaseDamage_returnsZero() {
        DamageModifier mod = DamageModifier.weakness();
        assertThat(mod.apply(BigDecimal.ZERO)).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void resistance_subtractsTwenty() {
        DamageModifier mod = DamageModifier.resistance();
        assertThat(mod.apply(BigDecimal.valueOf(50))).isEqualByComparingTo(BigDecimal.valueOf(30));
    }

    @Test
    void resistance_clampedToZero_whenDamageBelowTwenty() {
        DamageModifier mod = DamageModifier.resistance();
        assertThat(mod.apply(BigDecimal.valueOf(10))).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void resistance_exactlyTwenty_returnsZero() {
        DamageModifier mod = DamageModifier.resistance();
        assertThat(mod.apply(BigDecimal.valueOf(20))).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void flat_positiveDelta_addsDamage() {
        DamageModifier mod = DamageModifier.flat(20);
        assertThat(mod.apply(BigDecimal.valueOf(30))).isEqualByComparingTo(BigDecimal.valueOf(50));
    }

    @Test
    void flat_negativeDelta_subtractsDamage() {
        DamageModifier mod = DamageModifier.flat(-20);
        assertThat(mod.apply(BigDecimal.valueOf(30))).isEqualByComparingTo(BigDecimal.valueOf(10));
    }

    @Test
    void flat_zeroDelta_returnsSame() {
        DamageModifier mod = DamageModifier.flat(0);
        assertThat(mod.apply(BigDecimal.valueOf(40))).isEqualByComparingTo(BigDecimal.valueOf(40));
    }

    @Test
    void defaultGetTarget_returnsAttacker() {
        DamageModifier mod = DamageModifier.flat(10);
        assertThat(mod.getTarget()).isEqualTo(DamageModifier.ModifierTarget.ATTACKER);
    }

    @Test
    void modifierTarget_enumValues() {
        assertThat(DamageModifier.ModifierTarget.values())
                .containsExactlyInAnyOrder(
                        DamageModifier.ModifierTarget.ATTACKER,
                        DamageModifier.ModifierTarget.DEFENDER);
    }
}
