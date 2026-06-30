package ar.edu.utn.frc.tup.piii.engine.strategy.trainer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("TrainerEffectRegistry")
class TrainerEffectRegistryTest {

    private TrainerEffectRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new TrainerEffectRegistry();
    }

    @Test
    @DisplayName("Shauna → efecto registrado")
    void shauna_presente() {
        assertThat(registry.find("Shauna")).isPresent();
    }

    @Test
    @DisplayName("Professor Sycamore → efecto registrado")
    void sycamore_presente() {
        assertThat(registry.find("Professor Sycamore")).isPresent();
    }

    @Test
    @DisplayName("Cassius → efecto registrado")
    void cassius_presente() {
        assertThat(registry.find("Cassius")).isPresent();
    }

    @Test
    @DisplayName("Roller Skates → efecto registrado")
    void rollerSkates_presente() {
        assertThat(registry.find("Roller Skates")).isPresent();
    }

    @Test
    @DisplayName("Super Potion → efecto registrado")
    void superPotion_presente() {
        assertThat(registry.find("Super Potion")).isPresent();
    }

    @Test
    @DisplayName("Professor's Letter → efecto registrado")
    void professorsLetter_presente() {
        assertThat(registry.find("Professor's Letter")).isPresent();
    }

    @Test
    @DisplayName("Team Flare Grunt → efecto registrado")
    void teamFlareGrunt_presente() {
        assertThat(registry.find("Team Flare Grunt")).isPresent();
    }

    @Test
    @DisplayName("Red Card → efecto registrado")
    void redCard_presente() {
        assertThat(registry.find("Red Card")).isPresent();
    }

    @Test
    @DisplayName("Max Revive → efecto registrado")
    void maxRevive_presente() {
        assertThat(registry.find("Max Revive")).isPresent();
    }

    @Test
    @DisplayName("Great Ball → efecto registrado")
    void greatBall_presente() {
        assertThat(registry.find("Great Ball")).isPresent();
    }

    @Test
    @DisplayName("Evosoda → efecto registrado")
    void evosoda_presente() {
        assertThat(registry.find("Evosoda")).isPresent();
    }

    @Test
    @DisplayName("Carta desconocida → Optional vacío")
    void cartaDesconocida_vacio() {
        Optional<TrainerCardEffect> result = registry.find("Unknown Card XYZ");
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("null → throws NullPointerException")
    void null_input_throws() {
        org.junit.jupiter.api.Assertions.assertThrows(NullPointerException.class, () -> registry.find(null));
    }
}
