package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.engine.KnockoutProcessor;
import ar.edu.utn.frc.tup.piii.engine.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.engine.model.KnockoutResult;
import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.StatusEffectResult;
import ar.edu.utn.frc.tup.piii.engine.model.VictoryResult;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.observer.GameEventPublisherInterface;
import ar.edu.utn.frc.tup.piii.engine.state.ActiveState;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import ar.edu.utn.frc.tup.piii.services.EventStoreService;
import ar.edu.utn.frc.tup.piii.services.StatusEffectManagerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BetweenTurnsPhaseTest {

    @Mock private StatusEffectManagerService statusEffectManager;
    @Mock private KnockoutProcessor knockoutProcessor;
    @Mock private VictoryConditionChecker victoryConditionChecker;
    @Mock private EventStoreService eventStore;
    @Mock private GameEventPublisherInterface eventPublisher;
    @Mock private PlayerGameState p1State;
    @Mock private PlayerGameState p2State;
    @Mock private PokemonCard activePokemon;

    private BetweenTurnsPhase phase;
    private UUID gameId;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        phase = new BetweenTurnsPhase(statusEffectManager, knockoutProcessor,
                victoryConditionChecker, eventStore, eventPublisher);
        gameId = UUID.randomUUID();
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();

        lenient().when(p1State.getPlayerId()).thenReturn(player1Id);
        lenient().when(p2State.getPlayerId()).thenReturn(player2Id);
        lenient().when(p1State.getActivePokemon()).thenReturn(null);
        lenient().when(p2State.getActivePokemon()).thenReturn(null);
        lenient().when(p1State.getPoints()).thenReturn(0);
        lenient().when(p2State.getPoints()).thenReturn(0);
        lenient().when(p1State.hasPokemonInPlay()).thenReturn(true);
        lenient().when(p2State.hasPokemonInPlay()).thenReturn(true);
        lenient().when(p1State.getPrizeCards()).thenReturn(new ArrayList<>(List.of(mock(ar.edu.utn.frc.tup.piii.engine.model.card.Card.class))));
        lenient().when(p2State.getPrizeCards()).thenReturn(new ArrayList<>(List.of(mock(ar.edu.utn.frc.tup.piii.engine.model.card.Card.class))));
        lenient().when(p1State.getDeckSize()).thenReturn(5);
        lenient().when(p2State.getDeckSize()).thenReturn(5);
    }

    private ActiveState createState() {
        Map<UUID, PlayerGameState> states = new HashMap<>();
        states.put(player1Id, p1State);
        states.put(player2Id, p2State);
        ActiveState state = new ActiveState(gameId, states, TurnPhaseTypeEnum.BETWEEN_TURNS);
        state.setCurrentTurnPlayerId(player1Id);
        return state;
    }

    @Test
    void getPhaseType_ShouldReturnBetweenTurns() {
        assertEquals(TurnPhaseTypeEnum.BETWEEN_TURNS, phase.getPhaseType());
    }

    @Test
    void getValidActions_ShouldBeEmpty() {
        Set<ActionTypeEnum> actions = phase.getValidActions(createState());
        assertTrue(actions.isEmpty());
    }

    @Test
    void onEnter_NoVictory_ShouldSwitchToOpponentAndTransitionToDraw() {
        ActiveState state = createState();
        // p1State and p2State getActivePokemon() return null (lenient), so processStatusEffects is never called
        when(victoryConditionChecker.check(anyInt(), anyInt(), anyBoolean(), anyBoolean(),
                anyBoolean(), any(), any(), any(), any(), any()))
                .thenReturn(Optional.empty());

        phase.onEnter(state);

        // After onEnter, the current player should have switched to player2
        assertEquals(player2Id, state.getCurrentTurnPlayerId());

        // handleAction should then transition to DRAW
        PhaseResult result = phase.handleAction(state, new PlayerAction(ActionTypeEnum.USE_ATTACK));
        assertEquals(TurnPhaseTypeEnum.DRAW, result.getNextPhase());
    }

    @Test
    void onEnter_VictoryDetected_ShouldTransitionToGameOver() {
        ActiveState state = createState();
        VictoryResult victory = VictoryResult.builder()
                .winnerId(player1Id).loserId(player2Id)
                .reason(ar.edu.utn.frc.tup.piii.enums.VictoryReasonEnum.POINTS)
                .detail("test").build();
        when(victoryConditionChecker.check(anyInt(), anyInt(), anyBoolean(), anyBoolean(),
                anyBoolean(), any(), any(), any(), any(), any()))
                .thenReturn(Optional.of(victory));

        phase.onEnter(state);

        PhaseResult result = phase.handleAction(state, new PlayerAction(ActionTypeEnum.USE_ATTACK));
        assertEquals(TurnPhaseTypeEnum.GAME_OVER, result.getNextPhase());
    }

    @Test
    void onEnter_WithActivePokemonAndStatusEffect_ShouldProcessStatus() {
        ActiveState state = createState();
        when(p1State.getActivePokemon()).thenReturn(activePokemon);
        when(activePokemon.getName()).thenReturn("Pikachu");
        StatusEffectResult statusResult = StatusEffectResult.damage(
                activePokemon, ar.edu.utn.frc.tup.piii.enums.StatusEffectEnum.POISONED, 1);
        when(statusEffectManager.processStatusEffects(activePokemon))
                .thenReturn(List.of(statusResult));
        when(knockoutProcessor.isKnockedOut(activePokemon)).thenReturn(false);
        when(victoryConditionChecker.check(anyInt(), anyInt(), anyBoolean(), anyBoolean(),
                anyBoolean(), any(), any(), any(), any(), any()))
                .thenReturn(Optional.empty());

        phase.onEnter(state);

        verify(statusEffectManager).processStatusEffects(activePokemon);
        verify(eventStore, atLeastOnce()).appendEvent(eq(gameId), any(), any());
    }

    @Test
    void onEnter_WithKnockedOutPokemon_ShouldProcessKO() {
        ActiveState state = createState();
        when(p1State.getActivePokemon()).thenReturn(activePokemon);
        when(activePokemon.getName()).thenReturn("Pikachu");
        when(statusEffectManager.processStatusEffects(activePokemon)).thenReturn(List.of());
        when(knockoutProcessor.isKnockedOut(activePokemon)).thenReturn(true);
        when(knockoutProcessor.process(any(), any(), any(), any(), any()))
                .thenReturn(KnockoutResult.builder()
                        .defeatedPokemon(activePokemon)
                        .ownerId(player1Id)
                        .opponentId(player2Id)
                        .prizeCardsGranted(1)
                        .replacementRequired(false)
                        .gameEnded(false)
                        .build());
        when(victoryConditionChecker.check(anyInt(), anyInt(), anyBoolean(), anyBoolean(),
                anyBoolean(), any(), any(), any(), any(), any()))
                .thenReturn(Optional.empty());

        phase.onEnter(state);

        verify(knockoutProcessor).process(any(), eq(activePokemon), eq(player1Id), any(), eq(gameId));
    }

    @Test
    void handleAction_BeforeOnEnter_ShouldDefaultToDraw() {
        // Default pendingTransition is DRAW
        ActiveState state = createState();
        PhaseResult result = phase.handleAction(state, new PlayerAction(ActionTypeEnum.USE_ATTACK));
        assertEquals(TurnPhaseTypeEnum.DRAW, result.getNextPhase());
    }
}
