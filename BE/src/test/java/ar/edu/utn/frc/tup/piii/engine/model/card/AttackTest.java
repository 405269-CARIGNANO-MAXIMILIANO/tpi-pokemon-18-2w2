package ar.edu.utn.frc.tup.piii.engine.model.card;

import ar.edu.utn.frc.tup.piii.enums.DamageTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.StatusEffectEnum;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AttackTest {

    private Attack buildThundershock() {
        return new Attack("Thundershock", 30,
                Map.of(EnergyTypeEnum.LIGHTNING, 1),
                "May paralyze",
                List.of(StatusEffectEnum.PARALYZED),
                DamageTypeEnum.NORMAL);
    }

    @Test
    void constructor_validArgs_setsAllFields() {
        Attack attack = buildThundershock();
        assertThat(attack.getName()).isEqualTo("Thundershock");
        assertThat(attack.getBaseDamage()).isEqualTo(30);
        assertThat(attack.getEnergyCost()).containsEntry(EnergyTypeEnum.LIGHTNING, 1);
        assertThat(attack.getEffect()).isEqualTo("May paralyze");
        assertThat(attack.getSpecialConditions()).containsExactly(StatusEffectEnum.PARALYZED);
        assertThat(attack.getDamageType()).isEqualTo(DamageTypeEnum.NORMAL);
    }

    @Test
    void constructor_zeroDamage_isAllowed() {
        Attack attack = new Attack("Splash", 0, Map.of(), null, List.of(), DamageTypeEnum.NORMAL);
        assertThat(attack.getBaseDamage()).isZero();
        assertThat(attack.getEffect()).isNull();
    }

    @Test
    void constructor_negativeDamage_throws() {
        assertThatThrownBy(() ->
                new Attack("Bad", -1, Map.of(), null, List.of(), DamageTypeEnum.NORMAL))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("baseDamage must be >= 0");
    }

    @Test
    void constructor_nullName_throws() {
        assertThatThrownBy(() ->
                new Attack(null, 10, Map.of(), null, List.of(), DamageTypeEnum.NORMAL))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void constructor_nullEnergyCost_throws() {
        assertThatThrownBy(() ->
                new Attack("Hit", 10, null, null, List.of(), DamageTypeEnum.NORMAL))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void constructor_nullSpecialConditions_throws() {
        assertThatThrownBy(() ->
                new Attack("Hit", 10, Map.of(), null, null, DamageTypeEnum.NORMAL))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void constructor_nullDamageType_throws() {
        assertThatThrownBy(() ->
                new Attack("Hit", 10, Map.of(), null, List.of(), null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void getEnergyCost_returnsUnmodifiable() {
        Attack attack = buildThundershock();
        assertThatThrownBy(() -> attack.getEnergyCost().put(EnergyTypeEnum.FIRE, 1))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void getSpecialConditions_returnsUnmodifiable() {
        Attack attack = buildThundershock();
        assertThatThrownBy(() -> attack.getSpecialConditions().add(StatusEffectEnum.BURNED))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void noSpecialConditions_returnsEmptyList() {
        Attack attack = new Attack("Tackle", 10, Map.of(), "Normal hit", List.of(), DamageTypeEnum.NORMAL);
        assertThat(attack.getSpecialConditions()).isEmpty();
    }
}
