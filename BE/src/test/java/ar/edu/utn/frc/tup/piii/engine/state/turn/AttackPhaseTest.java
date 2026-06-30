package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.engine.EnergyValidator;
import ar.edu.utn.frc.tup.piii.engine.KnockoutProcessor;
import ar.edu.utn.frc.tup.piii.engine.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackPipeline;
import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.observer.GameEventPublisherInterface;
import ar.edu.utn.frc.tup.piii.engine.state.ActiveState;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import ar.edu.utn.frc.tup.piii.services.EventStoreService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttackPhaseTest {

    @Mock private AttackPipeline attackPipeline;
    @Mock private KnockoutProcessor knockoutProcessor;
    @Mock private VictoryConditionChecker victoryConditionChecker;
    @Mock private RuleValidator ruleValidator;
    @Mock private EnergyValidator energyValidator;
    @Mock private EventStoreService eventStore;
    @Mock private GameEventPublisherInterface eventPublisher;
    @Mock private ApplicationEventPublisher missionEventPublisher;
    @Mock private PlayerGameState player1State;
    @Mock private PlayerGameState player2State;

    private AttackPhase attackPhase;
    private UUID gameId;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        attackPhase = new AttackPhase(
                attackPipeline, knockoutProcessor, victoryConditionChecker,
                ruleValidator, energyValidator, eventStore,
                eventPublisher, missionEventPublisher);
        gameId = UUID.randomUUID();
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        lenient().when(player1State.getPlayerId()).thenReturn(player1Id);
        lenient().when(player2State.getPlayerId()).thenReturn(player2Id);
    }

    private ActiveState createActiveState(int turnNumber) {
        Map<UUID, PlayerGameState> states = new HashMap<>();
        states.put(player1Id, player1State);
        states.put(player2Id, player2State);
        ActiveState state = new ActiveState(gameId, states, TurnPhaseTypeEnum.ATTACK);
        state.setTurnNumber(turnNumber);
        state.setCurrentTurnPlayerId(player1Id);
        return state;
    }

    // ── getValidActions ────────────────────────────────────────────────────────

    @Test
    void getValidActions_OnTurn1_ShouldReturnOnlySkipAttack() {
        ActiveState state = createActiveState(1);

        Set<ActionTypeEnum> actions = attackPhase.getValidActions(state);

        assertEquals(Set.of(ActionTypeEnum.SKIP_ATTACK), actions);
    }

    @Test
    void getValidActions_AfterTurn1_ShouldReturnBothActions() {
        ActiveState state = createActiveState(2);

        Set<ActionTypeEnum> actions = attackPhase.getValidActions(state);

        assertTrue(actions.contains(ActionTypeEnum.USE_ATTACK));
        assertTrue(actions.contains(ActionTypeEnum.SKIP_ATTACK));
        assertEquals(2, actions.size());
    }

    // ── handleAction ──────────────────────────────────────────────────────────

    @Test
    void handleAction_UseAttackOnTurn1_ShouldReturnFailure() {
        ActiveState state = createActiveState(1);
        PlayerAction action = new PlayerAction(ActionTypeEnum.USE_ATTACK, null, null, null);

        PhaseResult result = attackPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("no puede atacar en el primer turno"));
    }

    @Test
    void handleAction_SkipAttackOnTurn1_ShouldReturnSuccess() {
        ActiveState state = createActiveState(1);
        PlayerAction action = new PlayerAction(ActionTypeEnum.SKIP_ATTACK, null, null, null);

        PhaseResult result = attackPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        assertEquals(TurnPhaseTypeEnum.BETWEEN_TURNS, result.getNextPhase());
        verify(eventStore).appendEvent(eq(gameId), any(), any());
    }

    @Test
    void handleAction_SkipAttackAfterTurn1_ShouldReturnSuccess() {
        ActiveState state = createActiveState(2);
        PlayerAction action = new PlayerAction(ActionTypeEnum.SKIP_ATTACK, null, null, null);

        PhaseResult result = attackPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        assertEquals(TurnPhaseTypeEnum.BETWEEN_TURNS, result.getNextPhase());
    }

    // ── getPhaseType ──────────────────────────────────────────────────────────

    @Test
    void getPhaseType_ShouldReturnAttack() {
        assertEquals(TurnPhaseTypeEnum.ATTACK, attackPhase.getPhaseType());
    }
}
