package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.EnergyValidator;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackPipeline;
import ar.edu.utn.frc.tup.piii.engine.model.ActionResult;
import ar.edu.utn.frc.tup.piii.engine.observer.GameEventPublisherInterface;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.turn.PlayerAction;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.TrainerEffectRegistry;
import ar.edu.utn.frc.tup.piii.services.CoinTossService;
import ar.edu.utn.frc.tup.piii.services.EventStoreService;
import ar.edu.utn.frc.tup.piii.services.FieldSetupService;
import ar.edu.utn.frc.tup.piii.services.StatusEffectManagerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/**
 * Unit tests for TurnManager session lifecycle and phase transition logic.
 *
 * Strategy: phases are created internally by TurnManager (not injectable), so tests use
 * GameState mocks that are NOT ActiveState instances — this causes phase-level code that
 * checks `instanceof ActiveState` to short-circuit safely without triggering NPEs.
 *
 * GAME_OVER phase is the simplest initial phase because its onEnter only logs.
 * DRAW phase is used when transitions are needed (DRAW → MAIN is a valid path).
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("TurnManager")
class TurnManagerTest {

    @Mock MulliganChecker mulliganChecker;
    @Mock CoinTossService coinTossService;
    @Mock FieldSetupService fieldSetupService;
    @Mock RuleValidator ruleValidator;
    @Mock EnergyValidator energyValidator;
    @Mock AttackPipeline attackPipeline;
    @Mock KnockoutProcessor knockoutProcessor;
    @Mock VictoryConditionChecker victoryConditionChecker;
    @Mock StatusEffectManagerService statusEffectManager;
    @Mock EventStoreService eventStore;
    @Mock GameEventPublisherInterface eventPublisher;
    @Mock ApplicationEventPublisher missionEventPublisher;
    @Mock TrainerEffectRegistry trainerEffectRegistry;
    @Mock GameState mockState;

    TurnManager turnManager;
    UUID gameId;

    @BeforeEach
    void setUp() {
        turnManager = new TurnManager(
                mulliganChecker, coinTossService, fieldSetupService,
                ruleValidator, energyValidator, attackPipeline, knockoutProcessor,
                victoryConditionChecker, statusEffectManager,
                eventStore, eventPublisher, missionEventPublisher,
                trainerEffectRegistry);
        gameId = UUID.randomUUID();
    }

    // ── initGame ──────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("initGame")
    class InitGame {

        @Test
        @DisplayName("Crea sesión con GAME_OVER como fase inicial y registra en el mapa")
        void initGame_gameOver_creaSession() {
            turnManager.initGame(gameId, mockState, TurnPhaseTypeEnum.GAME_OVER);

            assertThat(turnManager.hasSession(gameId)).isTrue();
            assertThat(turnManager.getCurrentPhaseType(gameId)).isEqualTo(TurnPhaseTypeEnum.GAME_OVER);
        }

        @Test
        @DisplayName("Crea sesión con DRAW como fase inicial")
        void initGame_draw_creaSession() {
            // DrawPhase.onEnter checks instanceof ActiveState — returns early for a mock GameState
            turnManager.initGame(gameId, mockState, TurnPhaseTypeEnum.DRAW);

            assertThat(turnManager.hasSession(gameId)).isTrue();
            assertThat(turnManager.getCurrentPhaseType(gameId)).isEqualTo(TurnPhaseTypeEnum.DRAW);
        }

        @Test
        @DisplayName("Crea sesión con SETUP como fase inicial (processMulligans llama calculateMulliganCount)")
        void initGame_setup_creaSession() {
            when(mulliganChecker.calculateMulliganCount()).thenReturn(10);

            turnManager.initGame(gameId, mockState, TurnPhaseTypeEnum.SETUP);

            assertThat(turnManager.hasSession(gameId)).isTrue();
            assertThat(turnManager.getCurrentPhaseType(gameId)).isEqualTo(TurnPhaseTypeEnum.SETUP);
        }

        @Test
        @DisplayName("Dos juegos distintos tienen sesiones independientes")
        void initGame_dosJuegos_sesionesIndependientes() {
            UUID gameId2 = UUID.randomUUID();

            turnManager.initGame(gameId, mockState, TurnPhaseTypeEnum.GAME_OVER);
            turnManager.initGame(gameId2, mockState, TurnPhaseTypeEnum.GAME_OVER);

            assertThat(turnManager.hasSession(gameId)).isTrue();
            assertThat(turnManager.hasSession(gameId2)).isTrue();
        }
    }

    // ── hasSession / getGameState ─────────────────────────────────────────────

    @Nested
    @DisplayName("hasSession / getGameState")
    class SessionAccess {

        @Test
        @DisplayName("hasSession retorna false para juego sin sesión")
        void hasSession_juegoDesconocido_falso() {
            assertThat(turnManager.hasSession(UUID.randomUUID())).isFalse();
        }

        @Test
        @DisplayName("getGameState retorna el mismo objeto GameState pasado en initGame")
        void getGameState_retornaElMismoEstado() {
            turnManager.initGame(gameId, mockState, TurnPhaseTypeEnum.GAME_OVER);

            assertThat(turnManager.getGameState(gameId)).isSameAs(mockState);
        }

        @Test
        @DisplayName("getGameState sin sesión lanza IllegalStateException")
        void getGameState_sinSesion_lanzaExcepcion() {
            assertThatThrownBy(() -> turnManager.getGameState(UUID.randomUUID()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("No active turn session");
        }
    }

    // ── removeSession ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("removeSession")
    class RemoveSession {

        @Test
        @DisplayName("removeSession elimina la sesión del juego")
        void removeSession_eliminaSesion() {
            turnManager.initGame(gameId, mockState, TurnPhaseTypeEnum.GAME_OVER);

            turnManager.removeSession(gameId);

            assertThat(turnManager.hasSession(gameId)).isFalse();
        }

        @Test
        @DisplayName("removeSession de juego inexistente no lanza excepción")
        void removeSession_juegoInexistente_idempotente() {
            turnManager.removeSession(UUID.randomUUID()); // debe ser no-op
        }

        @Test
        @DisplayName("removeSession solo elimina el juego indicado, los demás permanecen")
        void removeSession_soloEliminaElIndicado() {
            UUID gameId2 = UUID.randomUUID();
            turnManager.initGame(gameId, mockState, TurnPhaseTypeEnum.GAME_OVER);
            turnManager.initGame(gameId2, mockState, TurnPhaseTypeEnum.GAME_OVER);

            turnManager.removeSession(gameId);

            assertThat(turnManager.hasSession(gameId)).isFalse();
            assertThat(turnManager.hasSession(gameId2)).isTrue();
        }
    }

    // ── transitionTo ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("transitionTo")
    class TransitionTo {

        @Test
        @DisplayName("DRAW → MAIN es una transición válida, retorna true")
        void drawAMain_transicionValida_retornaTrue() {
            // DrawPhase.onEnter/onExit solo necesitan estado no nulo y no ActiveState
            turnManager.initGame(gameId, mockState, TurnPhaseTypeEnum.DRAW);

            boolean result = turnManager.transitionTo(gameId, TurnPhaseTypeEnum.MAIN);

            assertThat(result).isTrue();
            assertThat(turnManager.getCurrentPhaseType(gameId)).isEqualTo(TurnPhaseTypeEnum.MAIN);
        }

        @Test
        @DisplayName("DRAW → BETWEEN_TURNS no es válida, retorna false y la fase no cambia")
        void drawABetweenTurns_transicionInvalida_retornaFalse() {
            turnManager.initGame(gameId, mockState, TurnPhaseTypeEnum.DRAW);

            boolean result = turnManager.transitionTo(gameId, TurnPhaseTypeEnum.BETWEEN_TURNS);

            assertThat(result).isFalse();
            assertThat(turnManager.getCurrentPhaseType(gameId)).isEqualTo(TurnPhaseTypeEnum.DRAW);
        }

        @Test
        @DisplayName("GAME_OVER → DRAW no es válida (sin transiciones desde GAME_OVER)")
        void gameOverADraw_transicionInvalida_retornaFalse() {
            turnManager.initGame(gameId, mockState, TurnPhaseTypeEnum.GAME_OVER);

            boolean result = turnManager.transitionTo(gameId, TurnPhaseTypeEnum.DRAW);

            assertThat(result).isFalse();
            assertThat(turnManager.getCurrentPhaseType(gameId)).isEqualTo(TurnPhaseTypeEnum.GAME_OVER);
        }

        @Test
        @DisplayName("DRAW → GAME_OVER es válida")
        void drawAGameOver_transicionValida_retornaTrue() {
            turnManager.initGame(gameId, mockState, TurnPhaseTypeEnum.DRAW);

            boolean result = turnManager.transitionTo(gameId, TurnPhaseTypeEnum.GAME_OVER);

            assertThat(result).isTrue();
            assertThat(turnManager.getCurrentPhaseType(gameId)).isEqualTo(TurnPhaseTypeEnum.GAME_OVER);
        }

        @Test
        @DisplayName("transitionTo sin sesión lanza IllegalStateException")
        void transitionTo_sinSesion_lanzaExcepcion() {
            assertThatThrownBy(() -> turnManager.transitionTo(UUID.randomUUID(), TurnPhaseTypeEnum.DRAW))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("La transición registra la fase anterior en el historial")
        void transicion_registraFaseAnteriorEnHistorial() {
            turnManager.initGame(gameId, mockState, TurnPhaseTypeEnum.DRAW);

            turnManager.transitionTo(gameId, TurnPhaseTypeEnum.MAIN);

            List<TurnPhaseTypeEnum> history = turnManager.getPhaseHistory(gameId);
            assertThat(history).contains(TurnPhaseTypeEnum.DRAW);
        }

        @Test
        @DisplayName("Dos transiciones consecutivas acumulan el historial: SETUP → DRAW → GAME_OVER")
        void dosTransiciones_historiaTieneDosFases() {
            // SETUP.onEnter llama calculateMulliganCount; SETUP.onExit llama fieldSetupService (void) y tossCoin (null-safe)
            when(mulliganChecker.calculateMulliganCount()).thenReturn(10);
            turnManager.initGame(gameId, mockState, TurnPhaseTypeEnum.SETUP);

            turnManager.transitionTo(gameId, TurnPhaseTypeEnum.DRAW);       // SETUP → DRAW
            turnManager.transitionTo(gameId, TurnPhaseTypeEnum.GAME_OVER);  // DRAW → GAME_OVER

            List<TurnPhaseTypeEnum> history = turnManager.getPhaseHistory(gameId);
            assertThat(history).containsExactly(TurnPhaseTypeEnum.SETUP, TurnPhaseTypeEnum.DRAW);
        }
    }

    // ── handleAction ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("handleAction")
    class HandleAction {

        @Test
        @DisplayName("GAME_OVER rechaza cualquier acción con failure")
        void gameOver_rechazaAccion_retornaFailure() {
            turnManager.initGame(gameId, mockState, TurnPhaseTypeEnum.GAME_OVER);
            PlayerAction action = new PlayerAction(ActionTypeEnum.DRAW_CARD);

            ActionResult result = turnManager.handleAction(gameId, action);

            assertThat(result.isSuccess()).isFalse();
            assertThat(result.getMessage()).contains("la partida ha terminado");
        }

        @Test
        @DisplayName("DRAW con acción DRAW_CARD → success con transición a MAIN")
        void draw_drawCard_successConTransicion() {
            turnManager.initGame(gameId, mockState, TurnPhaseTypeEnum.DRAW);
            PlayerAction action = new PlayerAction(ActionTypeEnum.DRAW_CARD);

            ActionResult result = turnManager.handleAction(gameId, action);

            assertThat(result.isSuccess()).isTrue();
            assertThat(result.hasTransition()).isTrue();
            assertThat(result.getNextPhase()).isEqualTo(TurnPhaseTypeEnum.MAIN);
            assertThat(turnManager.getCurrentPhaseType(gameId)).isEqualTo(TurnPhaseTypeEnum.MAIN);
        }

        @Test
        @DisplayName("DRAW con acción inválida (END_TURN) → excepción capturada, rollback a DRAW")
        void draw_accionInvalida_rollback() {
            turnManager.initGame(gameId, mockState, TurnPhaseTypeEnum.DRAW);
            PlayerAction invalidAction = new PlayerAction(ActionTypeEnum.END_TURN);

            // END_TURN no está en los validActions de DrawPhase → BaseTurnPhase.validateAction lanza
            ActionResult result = turnManager.handleAction(gameId, invalidAction);

            assertThat(result.isSuccess()).isFalse();
            assertThat(result.getMessage()).contains("Error interno");
            // La fase debe volver a DRAW (rollback)
            assertThat(turnManager.getCurrentPhaseType(gameId)).isEqualTo(TurnPhaseTypeEnum.DRAW);
        }

        @Test
        @DisplayName("DRAW con PLAY_ITEM_TRAINER → success sin transición (permanece en DRAW)")
        void draw_playItemTrainer_successSinTransicion() {
            turnManager.initGame(gameId, mockState, TurnPhaseTypeEnum.DRAW);
            PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_ITEM_TRAINER);

            ActionResult result = turnManager.handleAction(gameId, action);

            assertThat(result.isSuccess()).isTrue();
            assertThat(result.hasTransition()).isFalse();
            assertThat(turnManager.getCurrentPhaseType(gameId)).isEqualTo(TurnPhaseTypeEnum.DRAW);
        }

        @Test
        @DisplayName("handleAction sin sesión lanza IllegalStateException")
        void sinSesion_lanzaExcepcion() {
            assertThatThrownBy(() -> turnManager.handleAction(
                    UUID.randomUUID(), new PlayerAction(ActionTypeEnum.DRAW_CARD)))
                    .isInstanceOf(IllegalStateException.class);
        }
    }

    // ── getCurrentValidActions ────────────────────────────────────────────────

    @Nested
    @DisplayName("getCurrentValidActions")
    class GetCurrentValidActions {

        @Test
        @DisplayName("Fase GAME_OVER → conjunto vacío de acciones")
        void gameOver_accionesVacias() {
            turnManager.initGame(gameId, mockState, TurnPhaseTypeEnum.GAME_OVER);

            Set<ActionTypeEnum> actions = turnManager.getCurrentValidActions(gameId);

            assertThat(actions).isEmpty();
        }

        @Test
        @DisplayName("Fase DRAW → incluye DRAW_CARD y PLAY_ITEM_TRAINER")
        void draw_accionesValidas() {
            turnManager.initGame(gameId, mockState, TurnPhaseTypeEnum.DRAW);

            Set<ActionTypeEnum> actions = turnManager.getCurrentValidActions(gameId);

            assertThat(actions).containsExactlyInAnyOrder(
                    ActionTypeEnum.DRAW_CARD,
                    ActionTypeEnum.PLAY_ITEM_TRAINER);
        }

        @Test
        @DisplayName("Fase SETUP → incluye CHOOSE_ACTIVE_POKEMON y CHOOSE_BENCH_POKEMON")
        void setup_accionesValidas() {
            when(mulliganChecker.calculateMulliganCount()).thenReturn(10);
            turnManager.initGame(gameId, mockState, TurnPhaseTypeEnum.SETUP);

            Set<ActionTypeEnum> actions = turnManager.getCurrentValidActions(gameId);

            assertThat(actions).containsExactlyInAnyOrder(
                    ActionTypeEnum.CHOOSE_ACTIVE_POKEMON,
                    ActionTypeEnum.CHOOSE_BENCH_POKEMON);
        }

        @Test
        @DisplayName("Fase MAIN → incluye END_TURN entre las acciones válidas")
        void main_incluyeEndTurn() {
            turnManager.initGame(gameId, mockState, TurnPhaseTypeEnum.DRAW);
            turnManager.transitionTo(gameId, TurnPhaseTypeEnum.MAIN);

            Set<ActionTypeEnum> actions = turnManager.getCurrentValidActions(gameId);

            assertThat(actions).contains(ActionTypeEnum.END_TURN);
        }

        @Test
        @DisplayName("getCurrentValidActions sin sesión lanza IllegalStateException")
        void sinSesion_lanzaExcepcion() {
            assertThatThrownBy(() -> turnManager.getCurrentValidActions(UUID.randomUUID()))
                    .isInstanceOf(IllegalStateException.class);
        }
    }

    // ── getPhaseHistory ───────────────────────────────────────────────────────

    @Nested
    @DisplayName("getPhaseHistory")
    class GetPhaseHistory {

        @Test
        @DisplayName("Sin transiciones → historial vacío")
        void sinTransiciones_historialVacio() {
            turnManager.initGame(gameId, mockState, TurnPhaseTypeEnum.GAME_OVER);

            assertThat(turnManager.getPhaseHistory(gameId)).isEmpty();
        }

        @Test
        @DisplayName("Historial es inmutable (retorna copia)")
        void historialEsInmutable() {
            turnManager.initGame(gameId, mockState, TurnPhaseTypeEnum.DRAW);

            List<TurnPhaseTypeEnum> history = turnManager.getPhaseHistory(gameId);
            assertThatThrownBy(() -> history.add(TurnPhaseTypeEnum.MAIN))
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }
}
