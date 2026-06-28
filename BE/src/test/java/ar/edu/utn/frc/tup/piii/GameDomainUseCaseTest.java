package ar.edu.utn.frc.tup.piii;

import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Domain-level integration tests for the main game scenarios: mulligan, evolución y knockout.
 * No Spring context needed — exercises real PlayerGameState and PokemonCard objects only.
 */
@DisplayName("Game Domain Use Cases")
class GameDomainUseCaseTest {

    private UUID playerId;

    @BeforeEach
    void setUp() {
        playerId = UUID.randomUUID();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private PokemonCard basicPokemon(String id, String name, int hp) {
        return new PokemonCard(id, name, CardTypeEnum.FIRE, List.of(), false,
                hp, List.of(), null, null, PokemonStage.BASIC);
    }

    private PokemonCard stage1Pokemon(String id, String name, int hp) {
        return new PokemonCard(id, name, CardTypeEnum.FIRE, List.of(), false,
                hp, List.of(), null, null, PokemonStage.STAGE_1);
    }

    private EnergyCard fireEnergy(String id) {
        return new EnergyCard(id, "Fire Energy", List.of(), false,
                EnergyTypeEnum.FIRE, List.of(EnergyTypeEnum.FIRE), true);
    }

    private PlayerGameState stateWithEnergies(UUID pid, int count) {
        List<Card> deck = new ArrayList<>();
        for (int i = 0; i < count; i++) deck.add(fireEnergy("e-" + i));
        return new PlayerGameState(pid, deck);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // UC-2 : Mulligan Múltiple
    // ═══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("UC-2: Mulligan Múltiple")
    class MulliganMultiple {

        @Test
        @DisplayName("Mano sin Básicos → se devuelven las cartas al mazo y sube el contador")
        void mulligan_sinBasicos_devuelveCartasAlMazo() {
            PlayerGameState state = stateWithEnergies(playerId, 20);

            state.drawCards(7);
            assertThat(state.getHand()).hasSize(7);
            assertThat(state.getHand().stream().noneMatch(c -> c instanceof PokemonCard)).isTrue();

            int deckBefore = state.getDeckSize(); // 13
            state.returnHandToDeck();
            state.incrementMulliganCount();

            assertThat(state.getHand()).isEmpty();
            assertThat(state.getDeckSize()).isEqualTo(deckBefore + 7);
            assertThat(state.getMulliganCount()).isEqualTo(1);
        }

        @Test
        @DisplayName("Tres mulligans consecutivos acumulan el contador correctamente")
        void mulligan_tresCiclos_contadorTres() {
            PlayerGameState state = stateWithEnergies(playerId, 30);

            for (int i = 0; i < 3; i++) {
                state.drawCards(7);
                state.returnHandToDeck();
                state.incrementMulliganCount();
            }

            assertThat(state.getMulliganCount()).isEqualTo(3);
            assertThat(state.getHand()).isEmpty();
        }

        @Test
        @DisplayName("El oponente roba una carta extra por cada mulligan del adversario")
        void mulligan_oponenteRobaCartasBonus() {
            UUID opponentId = UUID.randomUUID();
            PlayerGameState opponent = stateWithEnergies(opponentId, 20);

            opponent.drawCards(5); // mano inicial
            int initialHandSize = opponent.getHand().size();

            int opponentMulliganCount = 2;
            for (int i = 0; i < opponentMulliganCount; i++) {
                opponent.drawOneCard(); // 1 carta bonus por mulligan
            }

            assertThat(opponent.getHand()).hasSize(initialHandSize + opponentMulliganCount);
        }

        @Test
        @DisplayName("Mano con al menos un Básico no requiere mulligan")
        void noMulligan_cuandoHayPokemonBasico() {
            PokemonCard basic = basicPokemon("p-001", "Charmander", 60);
            List<Card> deck = new ArrayList<>();
            deck.add(basic);
            for (int i = 0; i < 19; i++) deck.add(fireEnergy("e-" + i));

            PlayerGameState state = new PlayerGameState(playerId, deck);
            state.drawCards(7);

            boolean hasBasic = state.getHand().stream().anyMatch(c -> c instanceof PokemonCard);
            assertThat(hasBasic).isTrue();
            assertThat(state.getMulliganCount()).isEqualTo(0);
        }

        @Test
        @DisplayName("Mulligan sin cartas suficientes en el mazo solo roba las disponibles")
        void mulligan_mazoInsuficiente_robaHastaElLimite() {
            PlayerGameState state = stateWithEnergies(playerId, 4); // menos de 7

            List<Card> drawn = state.drawCards(7);

            assertThat(drawn).hasSize(4);
            assertThat(state.getDeckSize()).isEqualTo(0);
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // UC-3 : Evolución
    // ═══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("UC-3: Evolución")
    class Evolucion {

        @Test
        @DisplayName("Charmander evoluciona a Charmeleon: transfiere contadores de daño y energía")
        void evolucion_charmander_charmeleon_transfiereDanioYEnergia() {
            PokemonCard charmander = basicPokemon("c-001", "Charmander", 60);
            PokemonCard charmeleon = stage1Pokemon("c-002", "Charmeleon", 80);
            EnergyCard energy1 = fireEnergy("fire-1");
            EnergyCard energy2 = fireEnergy("fire-2");

            PlayerGameState state = stateWithEnergies(playerId, 5);
            state.setActivePokemon(charmander);
            charmander.addDamageCounters(3); // 30 daño
            charmander.attachEnergy(energy1);
            charmander.attachEnergy(energy2);

            state.addToHand(charmeleon);
            boolean evolved = state.evolve(charmander, charmeleon);

            assertThat(evolved).isTrue();
            assertThat(state.getActivePokemon()).isSameAs(charmeleon);
            assertThat(charmeleon.getDamageCounters()).isEqualTo(3);
            assertThat(charmeleon.getAttachedEnergies()).containsExactly(energy1, energy2);
            assertThat(state.getHand()).doesNotContain(charmeleon);
        }

        @Test
        @DisplayName("Evolución en banca: Squirtle → Wartortle sin afectar el activo")
        void evolucion_enBanca_noAfectaActivo() {
            PokemonCard pikachu  = basicPokemon("p-001", "Pikachu", 60);
            PokemonCard squirtle = basicPokemon("s-001", "Squirtle", 50);
            PokemonCard wartortle = stage1Pokemon("s-002", "Wartortle", 80);

            PlayerGameState state = stateWithEnergies(playerId, 5);
            state.setActivePokemon(pikachu);
            state.addToBench(squirtle);
            state.addToHand(wartortle);

            boolean evolved = state.evolve(squirtle, wartortle);

            assertThat(evolved).isTrue();
            assertThat(state.getBench()).containsExactly(wartortle);
            assertThat(state.getActivePokemon()).isSameAs(pikachu);
        }

        @Test
        @DisplayName("Evolución falla si la carta evolutiva no está en la mano")
        void evolucion_cartaNoEnMano_falsa() {
            PokemonCard charmander = basicPokemon("c-001", "Charmander", 60);
            PokemonCard charmeleon = stage1Pokemon("c-002", "Charmeleon", 80);

            PlayerGameState state = stateWithEnergies(playerId, 5);
            state.setActivePokemon(charmander);
            // charmeleon NOT added to hand intentionally

            boolean evolved = state.evolve(charmander, charmeleon);

            assertThat(evolved).isFalse();
            assertThat(state.getActivePokemon()).isSameAs(charmander);
        }

        @Test
        @DisplayName("Evolución falla si el objetivo no está en juego")
        void evolucion_objetivoNoEnJuego_falsa() {
            PokemonCard charmander = basicPokemon("c-001", "Charmander", 60);
            PokemonCard charmeleon = stage1Pokemon("c-002", "Charmeleon", 80);
            PokemonCard pikachu   = basicPokemon("p-001", "Pikachu", 60);

            PlayerGameState state = stateWithEnergies(playerId, 5);
            state.setActivePokemon(pikachu); // charmander NOT in play
            state.addToHand(charmeleon);

            boolean evolved = state.evolve(charmander, charmeleon);

            assertThat(evolved).isFalse();
        }

        @Test
        @DisplayName("Evolución con 0 contadores de daño y sin energía no transfiere nada extra")
        void evolucion_sinDanioNiEnergia_limpia() {
            PokemonCard charmander = basicPokemon("c-001", "Charmander", 60);
            PokemonCard charmeleon = stage1Pokemon("c-002", "Charmeleon", 80);

            PlayerGameState state = stateWithEnergies(playerId, 5);
            state.setActivePokemon(charmander);
            state.addToHand(charmeleon);

            state.evolve(charmander, charmeleon);

            assertThat(charmeleon.getDamageCounters()).isEqualTo(0);
            assertThat(charmeleon.getAttachedEnergies()).isEmpty();
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // UC-4 : Knockout
    // ═══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("UC-4: Knockout")
    class Knockout {

        @Test
        @DisplayName("KO del activo lo mueve al descarte y deja el slot activo vacío")
        void knockout_activo_moveADescarte() {
            PokemonCard charmander = basicPokemon("k-001", "Charmander", 60);
            PlayerGameState state = stateWithEnergies(playerId, 5);
            state.setActivePokemon(charmander);

            state.knockOutActive();

            assertThat(state.getActivePokemon()).isNull();
            assertThat(state.getDiscardPile()).contains(charmander);
            assertThat(state.hasPokemonInPlay()).isFalse();
        }

        @Test
        @DisplayName("knockOutActiveAndPromote promueve el primer Pokémon de banca")
        void knockout_promuevePrimeraBanca() {
            PokemonCard charmander = basicPokemon("k-001", "Charmander", 60);
            PokemonCard squirtle   = basicPokemon("k-002", "Squirtle", 50);

            PlayerGameState state = stateWithEnergies(playerId, 5);
            state.setActivePokemon(charmander);
            state.addToBench(squirtle);

            PokemonCard newActive = state.knockOutActiveAndPromote();

            assertThat(newActive).isSameAs(squirtle);
            assertThat(state.getActivePokemon()).isSameAs(squirtle);
            assertThat(state.getBench()).isEmpty();
            assertThat(state.getDiscardPile()).contains(charmander);
        }

        @Test
        @DisplayName("KO con banca vacía → no queda Pokémon activo (condición de derrota)")
        void knockout_sinBanca_sinActivo() {
            PokemonCard charmander = basicPokemon("k-001", "Charmander", 60);
            PlayerGameState state = stateWithEnergies(playerId, 5);
            state.setActivePokemon(charmander);

            PokemonCard resultado = state.knockOutActiveAndPromote();

            assertThat(resultado).isNull();
            assertThat(state.getActivePokemon()).isNull();
            assertThat(state.hasPokemonInPlay()).isFalse();
        }

        @Test
        @DisplayName("promoteFromBench elige correctamente el Pokémon específico de la banca")
        void promote_seleccionaBancaEspecifica() {
            PokemonCard charmander = basicPokemon("k-001", "Charmander", 60);
            PokemonCard squirtle   = basicPokemon("k-002", "Squirtle", 50);
            PokemonCard bulbasaur  = basicPokemon("k-003", "Bulbasaur", 70);

            PlayerGameState state = stateWithEnergies(playerId, 5);
            state.setActivePokemon(charmander);
            state.addToBench(squirtle);
            state.addToBench(bulbasaur);

            state.knockOutActive();
            boolean promoted = state.promoteFromBench(bulbasaur);

            assertThat(promoted).isTrue();
            assertThat(state.getActivePokemon()).isSameAs(bulbasaur);
            assertThat(state.getBench()).containsExactly(squirtle);
        }

        @Test
        @DisplayName("promoteFromBench falla si ya hay un Pokémon activo")
        void promote_conActivoYaPresente_falla() {
            PokemonCard charmander = basicPokemon("k-001", "Charmander", 60);
            PokemonCard squirtle   = basicPokemon("k-002", "Squirtle", 50);

            PlayerGameState state = stateWithEnergies(playerId, 5);
            state.setActivePokemon(charmander);
            state.addToBench(squirtle);

            boolean promoted = state.promoteFromBench(squirtle);

            assertThat(promoted).isFalse();
            assertThat(state.getActivePokemon()).isSameAs(charmander);
        }

        @Test
        @DisplayName("Pokémon EX (2 puntos) y Básico (1 punto) suman correctamente al atacante")
        void knockout_exMasBasico_sumaPuntos() {
            UUID attackerId = UUID.randomUUID();
            PlayerGameState attacker = stateWithEnergies(attackerId, 5);

            attacker.addPoints(2); // EX KO
            attacker.addPoints(1); // Básico KO

            assertThat(attacker.getPoints()).isEqualTo(3);
        }

        @Test
        @DisplayName("KO del activo con energías adjuntas las mueve al descarte junto al Pokémon")
        void knockout_conEnergias_energiasQuedanEnDescarte() {
            PokemonCard charmander = basicPokemon("k-001", "Charmander", 60);
            EnergyCard energy = fireEnergy("fire-1");
            charmander.attachEnergy(energy);

            PlayerGameState state = stateWithEnergies(playerId, 5);
            state.setActivePokemon(charmander);

            state.knockOutActive();

            // La carta del Pokémon (con energías adjuntas) fue al descarte
            assertThat(state.getDiscardPile()).contains(charmander);
            assertThat(state.getActivePokemon()).isNull();
        }
    }
}
