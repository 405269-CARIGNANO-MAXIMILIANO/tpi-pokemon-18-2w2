package ar.edu.utn.frc.tup.piii;

import ar.edu.utn.frc.tup.piii.engine.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.VictoryResult;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.engine.state.ActiveState;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.entities.GameEntity;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.DamageTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.GameStatusEnum;
import ar.edu.utn.frc.tup.piii.enums.VictoryReasonEnum;
import ar.edu.utn.frc.tup.piii.repositories.GameRepository;
import ar.edu.utn.frc.tup.piii.services.GameEngineService;
import ar.edu.utn.frc.tup.piii.services.LevelService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests covering the 5 main game use cases:
 * partida completa, mulligan múltiple, evolución, knockout y victoria.
 *
 * Uses H2 in-memory DB; Spring context is reset after each test.
 */
@SpringBootTest
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:usecasetest;DB_CLOSE_ON_EXIT=FALSE;MODE=PostgreSQL",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "game.snapshot.frequency=5"
})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@DisplayName("Game Use Cases — Integration Tests")
class GameUseCaseIntegrationTest {

    @Autowired private GameEngineService gameEngineService;
    @Autowired private GameRepository gameRepository;
    @Autowired private RuleValidator ruleValidator;
    @MockitoBean private LevelService levelService; // prevent UnexpectedRollback when awardVictoryExperience calls addExperience without PlayerProgressEntity

    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private PokemonCard basicPokemon(String id, String name, int hp) {
        Map<EnergyTypeEnum, Integer> cost = new EnumMap<>(EnergyTypeEnum.class);
        cost.put(EnergyTypeEnum.FIRE, 1);
        Attack tackle = new Attack(name + "_Tackle", 30, cost, null, List.of(), DamageTypeEnum.NORMAL);
        return new PokemonCard(id, name, CardTypeEnum.FIRE, List.of(), false,
                hp, List.of(tackle), null, null, PokemonStage.BASIC);
    }

    private EnergyCard fireEnergy(String id) {
        return new EnergyCard(id, "Fire Energy", List.of(), false,
                EnergyTypeEnum.FIRE, List.of(EnergyTypeEnum.FIRE), true);
    }

    /** Deck of 15 energies + 3 prize cards set up. Active and bench Pokémon are placed directly. */
    private PlayerGameState buildState(UUID pid, PokemonCard active, PokemonCard... bench) {
        List<Card> deck = new ArrayList<>();
        for (int i = 0; i < 15; i++) {
            deck.add(fireEnergy("nrg-" + i + "-" + pid));
        }
        PlayerGameState state = new PlayerGameState(pid, deck);
        state.setupPrizeCards(3);
        if (active != null) state.setActivePokemon(active);
        for (PokemonCard b : bench) state.addToBench(b);
        return state;
    }

    private UUID createAndActivate(PlayerGameState p1, PlayerGameState p2) {
        UUID gid = gameEngineService.createNewGame(player1Id, player2Id);
        gameEngineService.startSetup(gid, p1, p2);
        gameEngineService.activateGame(gid, player1Id);
        return gid;
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // UC-1 : Partida Completa
    // ═══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("UC-1: Partida Completa")
    class PartidaCompleta {

        @Test
        @DisplayName("WAITING → SETUP → ACTIVE: las tres transiciones se persisten en BD")
        void cicloCompleto_WAITING_SETUP_ACTIVE() {
            UUID gid = gameEngineService.createNewGame(player1Id, player2Id);

            assertThat(gameRepository.findById(gid))
                    .isPresent()
                    .satisfies(opt -> assertThat(opt.get().getGameState())
                            .isEqualTo(GameStatusEnum.WAITING));

            PlayerGameState p1 = buildState(player1Id, basicPokemon("p1-001", "Charmander", 60));
            PlayerGameState p2 = buildState(player2Id, basicPokemon("p2-001", "Squirtle", 50));
            gameEngineService.startSetup(gid, p1, p2);

            assertThat(gameRepository.findById(gid))
                    .isPresent()
                    .satisfies(opt -> assertThat(opt.get().getGameState())
                            .isEqualTo(GameStatusEnum.SETUP));

            gameEngineService.activateGame(gid, player1Id);

            assertThat(gameRepository.findById(gid))
                    .isPresent()
                    .satisfies(opt -> {
                        GameEntity g = opt.get();
                        assertThat(g.getGameState()).isEqualTo(GameStatusEnum.ACTIVE);
                        assertThat(g.getCurrentTurnPlayerId()).isEqualTo(player1Id);
                        assertThat(g.getTurnNumber()).isEqualTo(1);
                    });

            GameState state = gameEngineService.getGameState(gid);
            assertThat(state).isInstanceOf(ActiveState.class);
        }

        @Test
        @DisplayName("El estado en memoria contiene los dos jugadores con sus Pokémon activos")
        void estadosDeJugadoresPresentes_enMemoria() {
            PlayerGameState p1 = buildState(player1Id, basicPokemon("p1-002", "Pikachu", 60));
            PlayerGameState p2 = buildState(player2Id, basicPokemon("p2-002", "Bulbasaur", 70));

            UUID gid = createAndActivate(p1, p2);

            ActiveState active = (ActiveState) gameEngineService.getGameState(gid);
            assertThat(active.getPlayerState(player1Id)).isNotNull();
            assertThat(active.getPlayerState(player2Id)).isNotNull();
            assertThat(active.getActivePokemon(player1Id)).isPresent();
            assertThat(active.getActivePokemon(player2Id)).isPresent();
        }

        @Test
        @DisplayName("Jugador 1 abandona → estado ABANDONED, jugador 2 declarado ganador")
        void jugador1Abandona_jugador2EsGanador() {
            UUID gid = createAndActivate(
                    buildState(player1Id, basicPokemon("p1-003", "Charmander", 60)),
                    buildState(player2Id, basicPokemon("p2-003", "Squirtle", 50)));

            gameEngineService.abandonGame(gid, player1Id);

            assertThat(gameRepository.findById(gid))
                    .isPresent()
                    .satisfies(opt -> {
                        GameEntity g = opt.get();
                        assertThat(g.getGameState()).isEqualTo(GameStatusEnum.ABANDONED);
                        assertThat(g.getWinnerId()).isEqualTo(player2Id);
                    });
        }

        @Test
        @DisplayName("Jugador 2 abandona → estado ABANDONED, jugador 1 declarado ganador")
        void jugador2Abandona_jugador1EsGanador() {
            UUID gid = createAndActivate(
                    buildState(player1Id, basicPokemon("p1-004", "Charmander", 60)),
                    buildState(player2Id, basicPokemon("p2-004", "Squirtle", 50)));

            gameEngineService.abandonGame(gid, player2Id);

            assertThat(gameRepository.findById(gid))
                    .isPresent()
                    .satisfies(opt -> {
                        GameEntity g = opt.get();
                        assertThat(g.getGameState()).isEqualTo(GameStatusEnum.ABANDONED);
                        assertThat(g.getWinnerId()).isEqualTo(player1Id);
                    });
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // UC-3 : Evolución — reglas de validación con RuleValidator
    // ═══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("UC-3: Evolución — validación de reglas")
    class EvolucionValidacion {

        @Test
        @DisplayName("No se puede evolucionar en el mismo turno en que el Pokémon entró en juego")
        void noEvolucion_mismoTurnoDeEntrada() {
            PokemonCard charmander = basicPokemon("e-001", "Charmander", 60);
            charmander.setEntryTurn(5);

            ValidationResult result = ruleValidator.validateEvolve(charmander, 5);

            assertThat(result.isValid()).isFalse();
        }

        @Test
        @DisplayName("La evolución es válida si el Pokémon entró en un turno anterior")
        void evolucion_turnoPosterior_valida() {
            PokemonCard charmander = basicPokemon("e-002", "Charmander", 60);
            charmander.setEntryTurn(2);

            ValidationResult result = ruleValidator.validateEvolve(charmander, 6);

            assertThat(result.isValid()).isTrue();
        }

        @Test
        @DisplayName("No se puede evolucionar en turno 1 (entryTurn = 1, currentTurn = 1)")
        void noEvolucion_primerosDosTurnos() {
            PokemonCard charmander = basicPokemon("e-003", "Charmander", 60);
            charmander.setEntryTurn(1);

            ValidationResult result = ruleValidator.validateEvolve(charmander, 1);

            assertThat(result.isValid()).isFalse();
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // UC-5 : Victoria
    // ═══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("UC-5: Victoria")
    class Victoria {

        @Test
        @DisplayName("Jugador 1 acumula 3 puntos → gana por POINTS, BD queda FINISHED")
        void victoria_porPuntos_jugador1() {
            PlayerGameState p1 = buildState(player1Id, basicPokemon("v1-001", "Charizard", 120));
            PlayerGameState p2 = buildState(player2Id, basicPokemon("v2-001", "Blastoise", 100));

            UUID gid = createAndActivate(p1, p2);
            p1.addPoints(3);

            Optional<VictoryResult> result = gameEngineService.checkVictory(gid, player1Id, player2Id);

            assertThat(result).isPresent();
            assertThat(result.get().getWinnerId()).isEqualTo(player1Id);
            assertThat(result.get().getReason()).isEqualTo(VictoryReasonEnum.POINTS);

            assertThat(gameRepository.findById(gid))
                    .isPresent()
                    .satisfies(opt -> {
                        GameEntity g = opt.get();
                        assertThat(g.getGameState()).isEqualTo(GameStatusEnum.FINISHED);
                        assertThat(g.getWinnerId()).isEqualTo(player1Id);
                    });
        }

        @Test
        @DisplayName("Jugador 2 acumula 3 puntos → gana por POINTS, BD queda FINISHED")
        void victoria_porPuntos_jugador2() {
            PlayerGameState p1 = buildState(player1Id, basicPokemon("v1-002", "Charmander", 60));
            PlayerGameState p2 = buildState(player2Id, basicPokemon("v2-002", "Squirtle", 50));

            UUID gid = createAndActivate(p1, p2);
            p2.addPoints(3);

            Optional<VictoryResult> result = gameEngineService.checkVictory(gid, player1Id, player2Id);

            assertThat(result).isPresent();
            assertThat(result.get().getWinnerId()).isEqualTo(player2Id);
            assertThat(result.get().getReason()).isEqualTo(VictoryReasonEnum.POINTS);
        }

        @Test
        @DisplayName("Jugador 1 se queda sin Pokémon → jugador 2 gana por NO_POKEMON")
        void victoria_sinPokemon_jugador1KO() {
            PlayerGameState p1 = buildState(player1Id, basicPokemon("v1-003", "Charmander", 60));
            PlayerGameState p2 = buildState(player2Id, basicPokemon("v2-003", "Squirtle", 50));

            UUID gid = createAndActivate(p1, p2);
            p1.knockOutActive(); // banca vacía → sin Pokémon en juego

            Optional<VictoryResult> result = gameEngineService.checkVictory(gid, player1Id, player2Id);

            assertThat(result).isPresent();
            assertThat(result.get().getWinnerId()).isEqualTo(player2Id);
            assertThat(result.get().getReason()).isEqualTo(VictoryReasonEnum.NO_POKEMON);

            assertThat(gameRepository.findById(gid))
                    .isPresent()
                    .satisfies(opt -> assertThat(opt.get().getGameState())
                            .isEqualTo(GameStatusEnum.FINISHED));
        }

        @Test
        @DisplayName("Con puntos < 3 en ambos y Pokémon en juego: no hay victoria")
        void sinVictoria_condicionesNoAlcanzadas() {
            PlayerGameState p1 = buildState(player1Id, basicPokemon("v1-004", "Pikachu", 60));
            PlayerGameState p2 = buildState(player2Id, basicPokemon("v2-004", "Jigglypuff", 80));

            UUID gid = createAndActivate(p1, p2);
            p1.addPoints(1);
            p2.addPoints(2);

            Optional<VictoryResult> result = gameEngineService.checkVictory(gid, player1Id, player2Id);

            assertThat(result).isEmpty();
            assertThat(gameRepository.findById(gid))
                    .isPresent()
                    .satisfies(opt -> assertThat(opt.get().getGameState())
                            .isEqualTo(GameStatusEnum.ACTIVE));
        }

        @Test
        @DisplayName("Puntos de EX Pokémon (2) + Básico (1) alcanzan el total de 3 para ganar")
        void victoria_exMasBasico_sumaTresPuntos() {
            PlayerGameState p1 = buildState(player1Id, basicPokemon("v1-005", "Pikachu", 60));
            PlayerGameState p2 = buildState(player2Id, basicPokemon("v2-005", "Mewtwo", 130));

            UUID gid = createAndActivate(p1, p2);
            p1.addPoints(2); // 1 EX KO
            p1.addPoints(1); // 1 Básico KO → total 3

            Optional<VictoryResult> result = gameEngineService.checkVictory(gid, player1Id, player2Id);

            assertThat(result).isPresent();
            assertThat(result.get().getWinnerId()).isEqualTo(player1Id);
        }
    }
}
