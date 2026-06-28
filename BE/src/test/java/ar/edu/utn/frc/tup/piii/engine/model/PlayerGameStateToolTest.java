package ar.edu.utn.frc.tup.piii.engine.model;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.engine.model.card.TrainerCard;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TrainerTypeEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("PlayerGameState — Tool knockout & moveBasicEnergyToHand")
class PlayerGameStateToolTest {

    private PlayerGameState ps;
    private PokemonCard active;
    private TrainerCard tool;

    @BeforeEach
    void setUp() {
        ps = new PlayerGameState(UUID.randomUUID(), new ArrayList<>());
        active = new PokemonCard("p-1", "Charmander", CardTypeEnum.FIRE,
                List.of(), false, 70, List.of(), null, null, PokemonStage.BASIC);
        tool = new TrainerCard("t-1", "Giant Cape", List.of(), false,
                TrainerTypeEnum.TOOL, "Adds 10 HP", false);
        ps.setActivePokemon(active);
    }

    // ── knockOutActive with tool ──────────────────────────────────────────────

    @Nested
    @DisplayName("knockOutActive — descarta herramienta")
    class KnockOutActiveWithTool {

        @Test
        @DisplayName("Pokémon con herramienta KO → herramienta va al descarte")
        void conHerramienta_herramientaEnDescarte() {
            active.equipTool(tool);

            ps.knockOutActive();

            assertThat(ps.getDiscardPile()).contains(tool);
            assertThat(active.getEquippedTool()).isNull();
        }

        @Test
        @DisplayName("Pokémon sin herramienta KO → descarte solo contiene el Pokémon")
        void sinHerramienta_soloPokeEnDescarte() {
            ps.knockOutActive();

            assertThat(ps.getDiscardPile()).containsExactly(active);
        }
    }

    // ── knockOutActiveAndPromote with tool ────────────────────────────────────

    @Nested
    @DisplayName("knockOutActiveAndPromote — descarta herramienta")
    class KnockOutAndPromoteWithTool {

        @Test
        @DisplayName("Pokémon con herramienta KO → herramienta va al descarte")
        void conHerramienta_herramientaEnDescarte() {
            PokemonCard bench = new PokemonCard("p-2", "Squirtle", CardTypeEnum.WATER,
                    List.of(), false, 60, List.of(), null, null, PokemonStage.BASIC);
            ps.addToBench(bench);
            active.equipTool(tool);

            ps.knockOutActiveAndPromote();

            assertThat(ps.getDiscardPile()).contains(tool);
            assertThat(active.getEquippedTool()).isNull();
        }
    }

    // ── moveBasicEnergyToHand ─────────────────────────────────────────────────

    @Nested
    @DisplayName("moveBasicEnergyToHand")
    class MoveBasicEnergyToHand {

        private EnergyCard basicFire;
        private EnergyCard basicWater;
        private EnergyCard specialEnergy;

        @BeforeEach
        void setUpDeck() {
            basicFire  = new EnergyCard("e-1", "Fire Energy",  List.of(), false, EnergyTypeEnum.FIRE,  List.of(EnergyTypeEnum.FIRE),  true);
            basicWater = new EnergyCard("e-2", "Water Energy", List.of(), false, EnergyTypeEnum.WATER, List.of(EnergyTypeEnum.WATER), true);
            specialEnergy = new EnergyCard("e-3", "Double Colorless", List.of(), false, EnergyTypeEnum.COLORLESS, List.of(EnergyTypeEnum.COLORLESS, EnergyTypeEnum.COLORLESS), false);

            List<Card> deck = new ArrayList<>(List.of(basicFire, basicWater, specialEnergy));
            ps = new PlayerGameState(UUID.randomUUID(), deck);
        }

        @Test
        @DisplayName("Mueve hasta N energías básicas del mazo a la mano")
        void mueveEnergiasBasicas() {
            int moved = ps.moveBasicEnergyToHand(2);

            assertThat(moved).isEqualTo(2);
            assertThat(ps.getHand()).contains(basicFire, basicWater);
            assertThat(ps.getHand()).doesNotContain(specialEnergy);
        }

        @Test
        @DisplayName("Energía Especial no se mueve")
        void energiaEspecial_noSeMueve() {
            ps.moveBasicEnergyToHand(10);

            assertThat(ps.getHand()).doesNotContain(specialEnergy);
        }

        @Test
        @DisplayName("count=0 → no mueve nada, retorna 0")
        void countCero_nada() {
            int moved = ps.moveBasicEnergyToHand(0);
            assertThat(moved).isEqualTo(0);
            assertThat(ps.getHand()).isEmpty();
        }

        @Test
        @DisplayName("Pide más de las disponibles → mueve todas las básicas")
        void pideMasDeDisponibles_mueveTodasLasBasicas() {
            int moved = ps.moveBasicEnergyToHand(10);
            assertThat(moved).isEqualTo(2);
        }
    }
}
