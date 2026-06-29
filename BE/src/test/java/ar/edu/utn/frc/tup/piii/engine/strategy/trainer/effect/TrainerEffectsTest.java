package ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect;

import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.engine.model.card.TrainerCard;
import ar.edu.utn.frc.tup.piii.enums.TrainerTypeEnum;
import ar.edu.utn.frc.tup.piii.engine.state.ActiveState;
import ar.edu.utn.frc.tup.piii.engine.state.turn.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.EffectResult;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.TrainerEffectContext;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TrainerTypeEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Trainer Effects")
class TrainerEffectsTest {

    @Mock ActiveState activeState;
    @Mock PlayerAction action;

    private PlayerGameState actingPlayer;
    private PlayerGameState opponentPlayer;

    @BeforeEach
    void setUp() {
        actingPlayer  = new PlayerGameState(UUID.randomUUID(), buildDeck(10));
        opponentPlayer = new PlayerGameState(UUID.randomUUID(), buildDeck(5));
    }

    private TrainerEffectContext ctx() {
        return new TrainerEffectContext(activeState, actingPlayer, opponentPlayer, action);
    }

    private List<Card> buildDeck(int size) {
        List<Card> deck = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            deck.add(new EnergyCard("e-" + i, "Fire Energy", List.of(), false,
                    EnergyTypeEnum.FIRE, List.of(EnergyTypeEnum.FIRE), true));
        }
        return deck;
    }

    private PokemonCard basicPokemon(String id, String name) {
        return new PokemonCard(id, name, CardTypeEnum.FIRE,
                List.of(), false, 70, List.of(), null, null, PokemonStage.BASIC);
    }

    // ── ShaunaEffect ──────────────────────────────────────────────────────────

    @Nested
    @DisplayName("ShaunaEffect — baraja mano al mazo y roba 5")
    class ShaunaEffectTest {

        @Test
        @DisplayName("Mano vacía, hay 5+ en mazo → roba exactamente 5")
        void hayCartas_roba5() {
            EffectResult result = new ShaunaEffect().apply(ctx());

            assertThat(result.success()).isTrue();
            assertThat(actingPlayer.getHand()).hasSize(5);
        }

        @Test
        @DisplayName("Con cartas en mano → las devuelve al mazo y roba 5")
        void conCartasEnMano_devuelveYRoba5() {
            actingPlayer.drawCards(3);
            int deckBefore = actingPlayer.getDeckSize(); // 10 - 3 = 7

            EffectResult result = new ShaunaEffect().apply(ctx());

            assertThat(result.success()).isTrue();
            assertThat(actingPlayer.getHand()).hasSize(5);
            // mazo debe tener: 7 + 3 (mano devuelta) - 5 (robadas) = 5
            assertThat(actingPlayer.getDeckSize()).isEqualTo(deckBefore + 3 - 5);
        }

        @Test
        @DisplayName("Hay menos de 5 en total → roba todas las disponibles sin fallar")
        void pocasCartas_robaTodas() {
            actingPlayer = new PlayerGameState(UUID.randomUUID(), buildDeck(3));

            EffectResult result = new ShaunaEffect().apply(ctx());

            assertThat(result.success()).isTrue();
            assertThat(actingPlayer.getHand()).hasSize(3);
        }
    }

    // ── ProfessorSycamoreEffect ───────────────────────────────────────────────

    @Nested
    @DisplayName("ProfessorSycamoreEffect — descarta mano y roba 7")
    class ProfessorSycamoreEffectTest {

        @Test
        @DisplayName("Descarta la mano y roba 7 nuevas cartas")
        void descartaManoBye7() {
            actingPlayer.drawCards(3);                // mano con 3 cartas
            List<Card> oldHand = List.copyOf(actingPlayer.getHand());

            EffectResult result = new ProfessorSycamoreEffect().apply(ctx());

            assertThat(result.success()).isTrue();
            assertThat(actingPlayer.getDiscardPile()).containsAll(oldHand);
            assertThat(actingPlayer.getHand()).hasSize(7);
            assertThat(actingPlayer.getHand()).doesNotContainAnyElementsOf(oldHand);
        }

        @Test
        @DisplayName("Mano vacía → sólo roba 7")
        void manoVacia_roba7() {
            EffectResult result = new ProfessorSycamoreEffect().apply(ctx());

            assertThat(result.success()).isTrue();
            assertThat(actingPlayer.getHand()).hasSize(7);
        }
    }

    // ── CassiusEffect ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("CassiusEffect — baraja 1 Pokémon y sus adjuntos al mazo")
    class CassiusEffectTest {

        @Test
        @DisplayName("Pokémon activo sin adjuntos → vuelve al mazo, slot queda vacío")
        void activoSinAdjuntos_vuelveAlMazo() {
            PokemonCard poke = basicPokemon("p-1", "Charmander");
            actingPlayer = new PlayerGameState(UUID.randomUUID(), buildDeck(5));
            actingPlayer.setActivePokemon(poke);
            when(action.getTargetId()).thenReturn(null);

            int deckBefore = actingPlayer.getDeckSize();
            EffectResult result = new CassiusEffect().apply(ctx());

            assertThat(result.success()).isTrue();
            assertThat(actingPlayer.getActivePokemon()).isNull();
            assertThat(actingPlayer.getDeckSize()).isEqualTo(deckBefore + 1); // +1 Pokémon
        }

        @Test
        @DisplayName("Pokémon activo con energía y herramienta → todo vuelve al mazo")
        void activoConAdjuntos_todoAlMazo() {
            PokemonCard poke = basicPokemon("p-1", "Charmander");
            EnergyCard fire = new EnergyCard("e-1", "Fire Energy", List.of(), false,
                    EnergyTypeEnum.FIRE, List.of(EnergyTypeEnum.FIRE), true);
            poke.attachEnergy(fire);
            TrainerCard tool = new TrainerCard("t-1", "Cape", List.of(), false,
                    TrainerTypeEnum.TOOL, "Adds HP", false);
            poke.equipTool(tool);

            actingPlayer = new PlayerGameState(UUID.randomUUID(), new ArrayList<>());
            actingPlayer.setActivePokemon(poke);
            when(action.getTargetId()).thenReturn(null);

            EffectResult result = new CassiusEffect().apply(ctx());

            assertThat(result.success()).isTrue();
            assertThat(actingPlayer.getDeckSize()).isEqualTo(3); // Pokémon + energía + herramienta
            assertThat(actingPlayer.getDiscardPile()).isEmpty();
        }

        @Test
        @DisplayName("Sin Pokémon objetivo → falla")
        void sinObjetivo_falla() {
            actingPlayer = new PlayerGameState(UUID.randomUUID(), new ArrayList<>());
            when(action.getTargetId()).thenReturn(null);

            EffectResult result = new CassiusEffect().apply(ctx());

            assertThat(result.success()).isFalse();
        }
    }

    // ── RollerSkatesEffect ────────────────────────────────────────────────────

    @Nested
    @DisplayName("RollerSkatesEffect — cara roba 3, cruz no roba")
    class RollerSkatesEffectTest {

        @Test
        @DisplayName("Cara → roba 3 cartas")
        void cara_roba3() {
            Random headsRandom = new Random() {
                @Override public boolean nextBoolean() { return true; }
            };
            EffectResult result = new RollerSkatesEffect(headsRandom).apply(ctx());

            assertThat(result.success()).isTrue();
            assertThat(actingPlayer.getHand()).hasSize(3);
            assertThat(result.message()).contains("heads");
        }

        @Test
        @DisplayName("Cruz → no roba cartas")
        void cruz_noRoba() {
            Random tailsRandom = new Random() {
                @Override public boolean nextBoolean() { return false; }
            };
            EffectResult result = new RollerSkatesEffect(tailsRandom).apply(ctx());

            assertThat(result.success()).isTrue();
            assertThat(actingPlayer.getHand()).isEmpty();
            assertThat(result.message()).contains("tails");
        }
    }

    // ── SuperPotionEffect ─────────────────────────────────────────────────────

    @Nested
    @DisplayName("SuperPotionEffect — cura 4 contadores y descarta 1 energía")
    class SuperPotionEffectTest {

        private PokemonCard charmander;
        private EnergyCard fire;

        @BeforeEach
        void setUpPokemon() {
            charmander = basicPokemon("p-1", "Charmander");
            charmander.addDamageCounters(6);
            fire = new EnergyCard("e-1", "Fire Energy", List.of(), false,
                    EnergyTypeEnum.FIRE, List.of(EnergyTypeEnum.FIRE), true);
            charmander.attachEnergy(fire);

            actingPlayer = new PlayerGameState(UUID.randomUUID(), new ArrayList<>());
            actingPlayer.setActivePokemon(charmander);
        }

        @Test
        @DisplayName("Pokémon activo con daño → cura 6 contadores y descarta 1 energía")
        void cura6ContadoresYDescarta1Energia() {
            when(action.getTargetId()).thenReturn(null);

            EffectResult result = new SuperPotionEffect().apply(ctx());

            assertThat(result.success()).isTrue();
            assertThat(charmander.getDamageCounters()).isEqualTo(0); // 6 counters - 6 healed = 0
            assertThat(actingPlayer.getDiscardPile()).containsExactly(fire);
        }

        @Test
        @DisplayName("Pokémon sin daño → falla con mensaje apropiado")
        void sinDanio_falla() {
            charmander = basicPokemon("p-2", "Squirtle");
            charmander.attachEnergy(fire);
            actingPlayer = new PlayerGameState(UUID.randomUUID(), new ArrayList<>());
            actingPlayer.setActivePokemon(charmander);
            when(action.getTargetId()).thenReturn(null);

            EffectResult result = new SuperPotionEffect().apply(ctx());

            assertThat(result.success()).isFalse();
            assertThat(result.message()).contains("no damage counters");
        }

        @Test
        @DisplayName("Pokémon sin energía → falla con mensaje apropiado")
        void sinEnergia_falla() {
            charmander = basicPokemon("p-3", "Vulpix");
            charmander.addDamageCounters(3);
            actingPlayer = new PlayerGameState(UUID.randomUUID(), new ArrayList<>());
            actingPlayer.setActivePokemon(charmander);
            when(action.getTargetId()).thenReturn(null);

            EffectResult result = new SuperPotionEffect().apply(ctx());

            assertThat(result.success()).isFalse();
            assertThat(result.message()).contains("no Energy to discard");
        }

        @Test
        @DisplayName("Sin Pokémon objetivo → falla")
        void sinObjetivo_falla() {
            actingPlayer = new PlayerGameState(UUID.randomUUID(), new ArrayList<>());
            when(action.getTargetId()).thenReturn("nonexistent");

            EffectResult result = new SuperPotionEffect().apply(ctx());

            assertThat(result.success()).isFalse();
        }
    }

    // ── ProfessorsLetterEffect ────────────────────────────────────────────────

    @Nested
    @DisplayName("ProfessorsLetterEffect — busca 2 Energías Básicas del mazo")
    class ProfessorsLetterEffectTest {

        @Test
        @DisplayName("Mazo con 2+ básicas → mueve exactamente 2 a la mano")
        void con2Basicas_mueve2() {
            List<Card> deck = new ArrayList<>();
            deck.add(new EnergyCard("e-1", "Fire Energy",  List.of(), false, EnergyTypeEnum.FIRE,  List.of(EnergyTypeEnum.FIRE),  true));
            deck.add(new EnergyCard("e-2", "Water Energy", List.of(), false, EnergyTypeEnum.WATER, List.of(EnergyTypeEnum.WATER), true));
            actingPlayer = new PlayerGameState(UUID.randomUUID(), deck);

            EffectResult result = new ProfessorsLetterEffect().apply(ctx());

            assertThat(result.success()).isTrue();
            assertThat(actingPlayer.getHand()).hasSize(2);
            assertThat(result.message()).contains("2");
        }

        @Test
        @DisplayName("Mazo sin básicas → éxito pero mensaje indica 0 encontradas")
        void sinBasicas_exitoMensaje0() {
            List<Card> deck = new ArrayList<>();
            deck.add(new EnergyCard("e-1", "DCE", List.of(), false,
                    EnergyTypeEnum.COLORLESS, List.of(EnergyTypeEnum.COLORLESS), false));
            actingPlayer = new PlayerGameState(UUID.randomUUID(), deck);

            EffectResult result = new ProfessorsLetterEffect().apply(ctx());

            assertThat(result.success()).isTrue();
            assertThat(actingPlayer.getHand()).isEmpty();
            assertThat(result.message()).contains("no Basic Energy");
        }
    }
}
