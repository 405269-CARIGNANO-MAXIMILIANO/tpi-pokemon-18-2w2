package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.engine.MulliganChecker;
import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.state.ActiveState;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.CoinResultEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import ar.edu.utn.frc.tup.piii.services.CoinTossService;
import ar.edu.utn.frc.tup.piii.services.FieldSetupService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SetupPhaseTest {

    @Mock private MulliganChecker mulliganChecker;
    @Mock private CoinTossService coinTossService;
    @Mock private FieldSetupService fieldSetupService;
    @Mock private PlayerGameState p1State;
    @Mock private PlayerGameState p2State;

    private SetupPhase setupPhase;
    private ActiveState activeState;

    @BeforeEach
    void setUp() {
        setupPhase = new SetupPhase(mulliganChecker, coinTossService, fieldSetupService);
        UUID p1 = UUID.randomUUID();
        UUID p2 = UUID.randomUUID();
        Map<UUID, PlayerGameState> states = new HashMap<>();
        states.put(p1, p1State);
        states.put(p2, p2State);
        activeState = new ActiveState(UUID.randomUUID(), states, TurnPhaseTypeEnum.SETUP);
        lenient().when(mulliganChecker.calculateMulliganCount()).thenReturn(0);
    }

    @Test
    void getPhaseType_ShouldReturnSetup() {
        assertEquals(TurnPhaseTypeEnum.SETUP, setupPhase.getPhaseType());
    }

    @Test
    void getValidActions_ShouldContainChooseActions() {
        Set<ActionTypeEnum> actions = setupPhase.getValidActions(activeState);
        assertTrue(actions.contains(ActionTypeEnum.CHOOSE_ACTIVE_POKEMON));
        assertTrue(actions.contains(ActionTypeEnum.CHOOSE_BENCH_POKEMON));
    }

    @Test
    void onEnter_ShouldNotThrow() {
        assertDoesNotThrow(() -> setupPhase.onEnter(activeState));
    }

    @Test
    void handleAction_ChooseActivePokemon_SetupNotComplete_ShouldReturnSuccess() {
        when(fieldSetupService.isSetupComplete(activeState)).thenReturn(false);
        PlayerAction action = new PlayerAction(ActionTypeEnum.CHOOSE_ACTIVE_POKEMON);

        PhaseResult result = setupPhase.handleAction(activeState, action);

        assertTrue(result.isSuccess());
        assertNull(result.getNextPhase());
    }

    @Test
    void handleAction_ChooseActivePokemon_SetupComplete_ShouldTransitionToDraw() {
        when(fieldSetupService.isSetupComplete(activeState)).thenReturn(true);
        PlayerAction action = new PlayerAction(ActionTypeEnum.CHOOSE_ACTIVE_POKEMON);

        PhaseResult result = setupPhase.handleAction(activeState, action);

        assertTrue(result.isSuccess());
        assertEquals(TurnPhaseTypeEnum.DRAW, result.getNextPhase());
    }

    @Test
    void handleAction_ChooseBenchPokemon_SetupNotComplete_ShouldReturnSuccess() {
        when(fieldSetupService.isSetupComplete(activeState)).thenReturn(false);
        PlayerAction action = new PlayerAction(ActionTypeEnum.CHOOSE_BENCH_POKEMON);

        PhaseResult result = setupPhase.handleAction(activeState, action);

        assertTrue(result.isSuccess());
        assertNull(result.getNextPhase());
    }

    @Test
    void handleAction_ChooseBenchPokemon_SetupComplete_ShouldTransitionToDraw() {
        when(fieldSetupService.isSetupComplete(activeState)).thenReturn(true);
        PlayerAction action = new PlayerAction(ActionTypeEnum.CHOOSE_BENCH_POKEMON);

        PhaseResult result = setupPhase.handleAction(activeState, action);

        assertTrue(result.isSuccess());
        assertEquals(TurnPhaseTypeEnum.DRAW, result.getNextPhase());
    }

    @Test
    void onExit_ShouldCallFieldSetupAndCoinToss() {
        when(coinTossService.tossCoin()).thenReturn(CoinResultEnum.HEADS);

        setupPhase.onExit(activeState);

        verify(fieldSetupService).configureInitialField(activeState);
        verify(coinTossService).tossCoin();
    }
}
