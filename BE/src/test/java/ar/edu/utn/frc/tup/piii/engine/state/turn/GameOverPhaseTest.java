package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.state.ActiveState;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

@ExtendWith(MockitoExtension.class)
class GameOverPhaseTest {

    private GameOverPhase gameOverPhase;
    private ActiveState activeState;

    @BeforeEach
    void setUp() {
        gameOverPhase = new GameOverPhase();
        UUID p1 = UUID.randomUUID();
        UUID p2 = UUID.randomUUID();
        Map<UUID, PlayerGameState> states = new HashMap<>();
        states.put(p1, mock(PlayerGameState.class));
        states.put(p2, mock(PlayerGameState.class));
        activeState = new ActiveState(UUID.randomUUID(), states, TurnPhaseTypeEnum.GAME_OVER);
    }

    @Test
    void getPhaseType_ShouldReturnGameOver() {
        assertEquals(TurnPhaseTypeEnum.GAME_OVER, gameOverPhase.getPhaseType());
    }

    @Test
    void getValidActions_ShouldBeEmpty() {
        Set<ActionTypeEnum> actions = gameOverPhase.getValidActions(activeState);
        assertTrue(actions.isEmpty());
    }

    @Test
    void handleAction_ShouldReturnFailure() {
        PlayerAction action = mock(PlayerAction.class);
        PhaseResult result = gameOverPhase.handleAction(activeState, action);
        assertFalse(result.isSuccess());
        assertNotNull(result.getMessage());
    }

    @Test
    void onEnter_ShouldNotThrow() {
        assertDoesNotThrow(() -> gameOverPhase.onEnter(activeState));
    }

    @Test
    void onExit_ShouldNotThrow() {
        assertDoesNotThrow(() -> gameOverPhase.onExit(activeState));
    }
}
