package ar.edu.utn.frc.tup.piii.engine.model.card;

import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TrainerTypeEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("PokemonCard — Tool & DamageCounters")
class PokemonCardTrainerTest {

    private PokemonCard charmander;
    private TrainerCard giantCape;

    @BeforeEach
    void setUp() {
        charmander = new PokemonCard("c-1", "Charmander", CardTypeEnum.FIRE,
                List.of(), false, 70, List.of(), null, null, PokemonStage.BASIC);
        giantCape = new TrainerCard("t-1", "Giant Cape", List.of(), false,
                TrainerTypeEnum.TOOL, "Adds 10 HP", false);
    }

    // ── equipTool ─────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("equipTool")
    class EquipTool {

        @Test
        @DisplayName("Equipa correctamente cuando no hay herramienta → retorna true")
        void sinHerramienta_equipaYRetornaTrue() {
            boolean result = charmander.equipTool(giantCape);

            assertThat(result).isTrue();
            assertThat(charmander.getEquippedTool()).isSameAs(giantCape);
        }

        @Test
        @DisplayName("Ya tiene herramienta → retorna false y no reemplaza")
        void conHerramienta_retornaFalse() {
            charmander.equipTool(giantCape);
            TrainerCard another = new TrainerCard("t-2", "Rocky Helmet", List.of(), false,
                    TrainerTypeEnum.TOOL, "Deals damage", false);

            boolean result = charmander.equipTool(another);

            assertThat(result).isFalse();
            assertThat(charmander.getEquippedTool()).isSameAs(giantCape);
        }
    }

    // ── detachTool ────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("detachTool")
    class DetachTool {

        @Test
        @DisplayName("Con herramienta → devuelve la herramienta y deja el slot vacío")
        void conHerramienta_devuelveYLimpia() {
            charmander.equipTool(giantCape);

            TrainerCard detached = charmander.detachTool();

            assertThat(detached).isSameAs(giantCape);
            assertThat(charmander.getEquippedTool()).isNull();
        }

        @Test
        @DisplayName("Sin herramienta → retorna null")
        void sinHerramienta_retornaNull() {
            assertThat(charmander.detachTool()).isNull();
        }
    }

    // ── removeDamageCounters ──────────────────────────────────────────────────

    @Nested
    @DisplayName("removeDamageCounters")
    class RemoveDamageCounters {

        @Test
        @DisplayName("Quita exactamente N contadores cuando hay suficientes")
        void quitaExactamenteN() {
            charmander.addDamageCounters(6);
            charmander.removeDamageCounters(4);
            assertThat(charmander.getDamageCounters()).isEqualTo(2);
        }

        @Test
        @DisplayName("Quita más contadores de los que hay → queda en 0, no negativo")
        void masDeLoQueHay_quedaEnCero() {
            charmander.addDamageCounters(2);
            charmander.removeDamageCounters(10);
            assertThat(charmander.getDamageCounters()).isEqualTo(0);
        }

        @Test
        @DisplayName("Sin daño previo → sigue en 0")
        void sinDanio_quedaEnCero() {
            charmander.removeDamageCounters(4);
            assertThat(charmander.getDamageCounters()).isEqualTo(0);
        }
    }
}
