package ar.edu.utn.frc.tup.piii.engine.model.card;

import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.SuperTypeEnum;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EnergyCardTest {

    private EnergyCard buildBasicFire() {
        return new EnergyCard("e1", "Fire Energy", List.of(), false,
                EnergyTypeEnum.FIRE, List.of(EnergyTypeEnum.FIRE), true);
    }

    @Test
    void constructor_validArgs_setsFields() {
        EnergyCard card = buildBasicFire();
        assertThat(card.getId()).isEqualTo("e1");
        assertThat(card.getName()).isEqualTo("Fire Energy");
        assertThat(card.getSuperType()).isEqualTo(SuperTypeEnum.ENERGY);
        assertThat(card.getEnergyType()).isEqualTo(EnergyTypeEnum.FIRE);
        assertThat(card.getProvides()).containsExactly(EnergyTypeEnum.FIRE);
        assertThat(card.isBasic()).isTrue();
    }

    @Test
    void constructor_nullEnergyType_throws() {
        assertThatThrownBy(() ->
                new EnergyCard("e1", "Energy", List.of(), false, null, List.of(EnergyTypeEnum.FIRE), true))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void constructor_nullProvides_throws() {
        assertThatThrownBy(() ->
                new EnergyCard("e1", "Energy", List.of(), false, EnergyTypeEnum.FIRE, null, true))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void constructor_emptyProvides_throws() {
        assertThatThrownBy(() ->
                new EnergyCard("e1", "Energy", List.of(), false, EnergyTypeEnum.FIRE, List.of(), true))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("provides must not be empty");
    }

    @Test
    void constructor_notBasic_setsFlag() {
        EnergyCard card = new EnergyCard("e2", "Double Colorless", List.of(), false,
                EnergyTypeEnum.COLORLESS, List.of(EnergyTypeEnum.COLORLESS, EnergyTypeEnum.COLORLESS), false);
        assertThat(card.isBasic()).isFalse();
        assertThat(card.getProvides()).hasSize(2);
    }

    @Test
    void getProvides_returnsUnmodifiableList() {
        EnergyCard card = buildBasicFire();
        assertThatThrownBy(() -> card.getProvides().add(EnergyTypeEnum.WATER))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
