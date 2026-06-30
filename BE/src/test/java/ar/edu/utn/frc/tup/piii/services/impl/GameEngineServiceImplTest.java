package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.response.GameStatusResponseDto;
import ar.edu.utn.frc.tup.piii.engine.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.TurnManager;
import ar.edu.utn.frc.tup.piii.engine.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackPipeline;
import ar.edu.utn.frc.tup.piii.engine.model.ActionResult;
import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.VictoryResult;
import ar.edu.utn.frc.tup.piii.engine.state.ActiveState;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.SetupState;
import ar.edu.utn.frc.tup.piii.engine.state.WaitingState;
import ar.edu.utn.frc.tup.piii.entities.GameEntity;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EventTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.GameStatusEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import ar.edu.utn.frc.tup.piii.repositories.GameRepository;
import ar.edu.utn.frc.tup.piii.services.EventStoreService;
import ar.edu.utn.frc.tup.piii.services.LevelService;
import ar.edu.utn.frc.tup.piii.services.StateSnapshotService;
import ar.edu.utn.frc.tup.piii.services.StatusEffectManagerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import ar.edu.utn.frc.tup.piii.engine.model.card.*;
import ar.edu.utn.frc.tup.piii.engine.model.ValidationResult;
import ar.edu.utn.frc.tup.piii.services.GameBootstrapService;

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
class GameEngineServiceImplTest {

    @Mock
    private RuleValidator ruleValidator;
    @Mock
    private StatusEffectManagerService statusEffectManager;
    @Mock
    private VictoryConditionChecker victoryConditionChecker;
    @Mock
    private TurnManager turnManager;
    @Mock
    private AttackPipeline attackPipeline;
    @Mock
    private EventStoreService eventStore;
    @Mock
    private StateSnapshotService snapshotService;
    @Mock
    private GameRepository gameRepository;
    @Mock
    private LevelService levelService;

    @InjectMocks
    private GameEngineServiceImpl service;

    private UUID gameId;
    private UUID player1Id;
    private UUID player2Id;
    private PlayerGameState player1State;
    private PlayerGameState player2State;
    private GameEntity gameEntity;

    @BeforeEach
    void setUp() {
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gameId = UUID.randomUUID();

        player1State = mock(PlayerGameState.class);
        player2State = mock(PlayerGameState.class);
        lenient().when(player1State.getPlayerId()).thenReturn(player1Id);
        lenient().when(player2State.getPlayerId()).thenReturn(player2Id);

        gameEntity = GameEntity.builder()
                .id(gameId)
                .player1Id(player1Id)
                .player2Id(player2Id)
                .gameState(GameStatusEnum.WAITING)
                .turnNumber(1)
                .build();
    }

    // ── Internal state helpers ────────────────────────────────────────────────

    private void addActiveGame(UUID id, GameState state) {
        Map<UUID, GameState> map = activeGamesField();
        map.put(id, state);
    }

    private void setCurrentTurnPlayer(UUID gameId, UUID playerId) {
        Map<UUID, UUID> map = currentTurnPlayerField();
        map.put(gameId, playerId);
    }

    @SuppressWarnings("unchecked")
    private Map<UUID, GameState> activeGamesField() {
        return (Map<UUID, GameState>) ReflectionTestUtils.getField(service, "activeGames");
    }

    @SuppressWarnings("unchecked")
    private Map<UUID, UUID> currentTurnPlayerField() {
        return (Map<UUID, UUID>) ReflectionTestUtils.getField(service, "currentTurnPlayer");
    }

    private Map<UUID, PlayerGameState> playerStateMap() {
        Map<UUID, PlayerGameState> m = new HashMap<>();
        m.put(player1Id, player1State);
        m.put(player2Id, player2State);
        return m;
    }

    private ActiveState createActiveState(TurnPhaseTypeEnum phase) {
        return new ActiveState(gameId, playerStateMap(), phase);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  createNewGame
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    void createNewGame_ShouldReturnGameId() {
        when(gameRepository.save(any(GameEntity.class))).thenReturn(gameEntity);

        UUID result = service.createNewGame(player1Id, player2Id);

        assertNotNull(result);
        assertEquals(gameId, result);
        verify(gameRepository).save(any(GameEntity.class));
        verify(eventStore).appendEvent(eq(gameId), eq(EventTypeEnum.GAME_CREATED), anyMap());
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  startSetup
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    void startSetup_ShouldInitializeSetupState() {
        addActiveGame(gameId, new WaitingState());
        when(gameRepository.findById(gameId)).thenReturn(Optional.of(gameEntity));

        service.startSetup(gameId, player1State, player2State);

        GameState state = activeGamesField().get(gameId);
        assertInstanceOf(SetupState.class, state);
        verify(turnManager).initGame(eq(gameId), any(SetupState.class), eq(TurnPhaseTypeEnum.SETUP));
        verify(gameRepository).save(gameEntity);
        assertEquals(GameStatusEnum.SETUP, gameEntity.getGameState());
    }

    @Test
    void startSetup_ShouldThrowWhenGameNotFound() {
        assertThrows(IllegalArgumentException.class,
                () -> service.startSetup(gameId, player1State, player2State));
    }

    @Test
    void startSetup_ShouldNotCrashWhenEntityNotFoundOnPersist() {
        addActiveGame(gameId, new WaitingState());
        when(gameRepository.findById(gameId)).thenReturn(Optional.empty());

        service.startSetup(gameId, player1State, player2State);

        verify(gameRepository, never()).save(any());
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  activateGame
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    void activateGame_ShouldTransitionToActive() {
        addActiveGame(gameId, new SetupState(gameId, playerStateMap()));
        when(gameRepository.findById(gameId)).thenReturn(Optional.of(gameEntity));

        service.activateGame(gameId, player1Id);

        GameState state = activeGamesField().get(gameId);
        assertInstanceOf(ActiveState.class, state);
        assertEquals(player1Id, currentTurnPlayerField().get(gameId));
        verify(turnManager).initGame(eq(gameId), any(ActiveState.class), eq(TurnPhaseTypeEnum.DRAW));
        verify(gameRepository).save(gameEntity);
        assertEquals(GameStatusEnum.ACTIVE, gameEntity.getGameState());
        verify(snapshotService).onPhaseTransition(eq(gameId), any(ActiveState.class), eq("DRAW"));
    }

    @Test
    void activateGame_ShouldThrowWhenNotInSetup() {
        addActiveGame(gameId, new WaitingState());

        assertThrows(IllegalStateException.class,
                () -> service.activateGame(gameId, player1Id));
    }

    @Test
    void activateGame_ShouldThrowWhenGameNotFound() {
        assertThrows(IllegalArgumentException.class,
                () -> service.activateGame(gameId, player1Id));
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  executeAction
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    void executeAction_ShouldReturnSuccessResult() {
        addActiveGame(gameId, createActiveState(TurnPhaseTypeEnum.MAIN));
        setCurrentTurnPlayer(gameId, player1Id);
        ActionResult success = ActionResult.success();
        when(turnManager.handleAction(eq(gameId), any())).thenReturn(success);

        ActionResult result = service.executeAction(gameId, player1Id, ActionTypeEnum.END_TURN);

        assertTrue(result.isSuccess());
        verify(eventStore).appendEvent(eq(gameId), eq(EventTypeEnum.TURN_ENDED), anyMap());
    }

    @Test
    void executeAction_ShouldHandleBetweenTurnsTransition() {
        ActiveState active = createActiveState(TurnPhaseTypeEnum.MAIN);
        addActiveGame(gameId, active);
        setCurrentTurnPlayer(gameId, player1Id);
        when(gameRepository.findById(gameId)).thenReturn(Optional.of(gameEntity));
        ActionResult transition = ActionResult.successWithTransition(TurnPhaseTypeEnum.BETWEEN_TURNS);
        when(turnManager.handleAction(eq(gameId), any())).thenReturn(transition);

        ActionResult result = service.executeAction(gameId, player1Id, ActionTypeEnum.END_TURN);

        assertTrue(result.isSuccess());
        assertTrue(result.hasTransition());
        assertEquals(TurnPhaseTypeEnum.BETWEEN_TURNS, result.getNextPhase());
        verify(eventStore).appendEvent(eq(gameId), eq(EventTypeEnum.TURN_ENDED), anyMap());
        verify(turnManager).transitionTo(gameId, TurnPhaseTypeEnum.DRAW);
        assertEquals(player2Id, currentTurnPlayerField().get(gameId));
        verify(gameRepository, atLeastOnce()).save(gameEntity);
        verify(eventStore).appendEvent(eq(gameId), eq(EventTypeEnum.TURN_STARTED), anyMap());
    }

    @Test
    void executeAction_WithNonBetweenTurnsTransition_ShouldNotCallHandleBetweenTurns() {
        addActiveGame(gameId, createActiveState(TurnPhaseTypeEnum.DRAW));
        setCurrentTurnPlayer(gameId, player1Id);
        ActionResult transition = ActionResult.successWithTransition(TurnPhaseTypeEnum.MAIN);
        when(turnManager.handleAction(eq(gameId), any())).thenReturn(transition);

        ActionResult result = service.executeAction(gameId, player1Id, ActionTypeEnum.DRAW_CARD);

        assertTrue(result.isSuccess());
        assertTrue(result.hasTransition());
        assertEquals(TurnPhaseTypeEnum.MAIN, result.getNextPhase());
        verify(turnManager, never()).transitionTo(gameId, TurnPhaseTypeEnum.DRAW);
        verify(eventStore).appendEvent(eq(gameId), eq(EventTypeEnum.TURN_ENDED), anyMap());
    }

    @Test
    void executeAction_ShouldReturnFailedResult() {
        addActiveGame(gameId, createActiveState(TurnPhaseTypeEnum.MAIN));
        setCurrentTurnPlayer(gameId, player1Id);
        ActionResult failure = ActionResult.failure("Cannot do that now");
        // ensureAttackPhase checks current phase before dispatching USE_ATTACK
        when(turnManager.getCurrentPhaseType(gameId)).thenReturn(TurnPhaseTypeEnum.MAIN);
        // ensureAttackPhase fires END_TURN to transition MAIN→ATTACK; simulate failure
        when(turnManager.handleAction(eq(gameId), any())).thenReturn(failure);

        ActionResult result = service.executeAction(gameId, player1Id, ActionTypeEnum.USE_ATTACK);

        assertFalse(result.isSuccess());
        assertEquals("Cannot do that now", result.getMessage());
        verify(eventStore, never()).appendEvent(any(), any(), any());
    }

    @Test
    void executeAction_ShouldThrowWhenNotPlayersTurn() {
        addActiveGame(gameId, createActiveState(TurnPhaseTypeEnum.MAIN));
        setCurrentTurnPlayer(gameId, player1Id);

        assertThrows(IllegalStateException.class,
                () -> service.executeAction(gameId, player2Id, ActionTypeEnum.END_TURN));
    }

    @Test
    void executeAction_ShouldThrowWhenGameNotFound() {
        assertThrows(IllegalArgumentException.class,
                () -> service.executeAction(gameId, player1Id, ActionTypeEnum.END_TURN));
    }

    @Test
    void executeAction_ShouldHandleBetweenTurnsWhenCurrentTurnPlayerIsNull() {
        addActiveGame(gameId, createActiveState(TurnPhaseTypeEnum.MAIN));
        ActionResult transition = ActionResult.successWithTransition(TurnPhaseTypeEnum.BETWEEN_TURNS);
        when(turnManager.handleAction(eq(gameId), any())).thenReturn(transition);

        ActionResult result = service.executeAction(gameId, player1Id, ActionTypeEnum.END_TURN);

        assertTrue(result.isSuccess());
        verify(eventStore).appendEvent(eq(gameId), eq(EventTypeEnum.TURN_ENDED), anyMap());
        verify(turnManager).transitionTo(gameId, TurnPhaseTypeEnum.DRAW);
    }

    @Test
    void executeAction_ShouldHandleBetweenTurnsWhenStateNotActive() {
        addActiveGame(gameId, new SetupState(gameId, playerStateMap()));
        setCurrentTurnPlayer(gameId, player1Id);
        ActionResult transition = ActionResult.successWithTransition(TurnPhaseTypeEnum.BETWEEN_TURNS);
        when(turnManager.handleAction(eq(gameId), any())).thenReturn(transition);

        ActionResult result = service.executeAction(gameId, player1Id, ActionTypeEnum.END_TURN);

        assertTrue(result.isSuccess());
        verify(turnManager).transitionTo(gameId, TurnPhaseTypeEnum.DRAW);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  getGameState
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    void getGameState_ShouldReturnState() {
        WaitingState expected = new WaitingState();
        addActiveGame(gameId, expected);

        GameState result = service.getGameState(gameId);

        assertSame(expected, result);
    }

    @Test
    void getGameState_ShouldThrowWhenGameNotFound() {
        assertThrows(IllegalArgumentException.class,
                () -> service.getGameState(gameId));
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  getValidActions
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    void getValidActions_ShouldReturnActions() {
        addActiveGame(gameId, new WaitingState());
        Set<ActionTypeEnum> expected = Set.of(ActionTypeEnum.DRAW_CARD);
        when(turnManager.getCurrentValidActions(gameId)).thenReturn(expected);

        Set<ActionTypeEnum> result = service.getValidActions(gameId);

        assertEquals(expected, result);
    }

    @Test
    void getValidActions_ShouldThrowWhenGameNotFound() {
        assertThrows(IllegalArgumentException.class,
                () -> service.getValidActions(gameId));
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  getGameStatus
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    void getGameStatus_ShouldReturnDto() {
        addActiveGame(gameId, createActiveState(TurnPhaseTypeEnum.DRAW));
        setCurrentTurnPlayer(gameId, player1Id);
        when(gameRepository.findById(gameId)).thenReturn(Optional.of(gameEntity));
        when(turnManager.getCurrentValidActions(gameId)).thenReturn(Set.of(ActionTypeEnum.DRAW_CARD));
        when(turnManager.getCurrentPhaseType(gameId)).thenReturn(TurnPhaseTypeEnum.DRAW);
        when(turnManager.getPhaseHistory(gameId)).thenReturn(List.of(TurnPhaseTypeEnum.DRAW));

        GameStatusResponseDto dto = service.getGameStatus(gameId);

        assertEquals(gameId, dto.gameId());
        assertEquals(GameStatusEnum.WAITING.name(), dto.gameState());
        assertEquals(TurnPhaseTypeEnum.DRAW.name(), dto.currentPhase());
        assertEquals(player1Id, dto.currentTurnPlayerId());
        assertEquals(1, dto.turnNumber());
        assertNull(dto.winnerId());
        assertEquals(Set.of("DRAW_CARD"), dto.validActions());
        assertEquals(List.of("DRAW"), dto.phaseHistory());
    }

    @Test
    void getGameStatus_ShouldThrowWhenGameNotFound() {
        assertThrows(IllegalArgumentException.class,
                () -> service.getGameStatus(gameId));
    }

    @Test
    void getGameStatus_ShouldThrowWhenEntityNotFound() {
        addActiveGame(gameId, new WaitingState());
        when(gameRepository.findById(gameId)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> service.getGameStatus(gameId));
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  checkVictory
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    void checkVictory_ShouldReturnEmptyWhenNotActive() {
        addActiveGame(gameId, new SetupState(gameId, playerStateMap()));

        Optional<VictoryResult> result = service.checkVictory(gameId, player1Id, player2Id);

        assertTrue(result.isEmpty());
        verify(victoryConditionChecker, never()).check(anyInt(), anyInt(), anyBoolean(), anyBoolean(), anyBoolean(), anyList(), anyList(), any(), any(), any());
    }

    @Test
    void checkVictory_ShouldReturnEmptyWhenNoVictory() {
        addActiveGame(gameId, createActiveState(TurnPhaseTypeEnum.ATTACK));
        when(victoryConditionChecker.check(anyInt(), anyInt(), anyBoolean(), anyBoolean(), anyBoolean(), anyList(), anyList(), any(), any(), any()))
                .thenReturn(Optional.empty());

        Optional<VictoryResult> result = service.checkVictory(gameId, player1Id, player2Id);

        assertTrue(result.isEmpty());
    }

    @Test
    void checkVictory_ShouldHandleVictoryAndCleanup() {
        addActiveGame(gameId, createActiveState(TurnPhaseTypeEnum.ATTACK));
        VictoryResult victory = VictoryResult.builder()
                .winnerId(player1Id)
                .loserId(player2Id)
                .build();
        when(victoryConditionChecker.check(anyInt(), anyInt(), anyBoolean(), anyBoolean(), anyBoolean(), anyList(), anyList(), eq(gameId), eq(player1Id), eq(player2Id)))
                .thenReturn(Optional.of(victory));
        when(gameRepository.findById(gameId)).thenReturn(Optional.of(gameEntity));

        Optional<VictoryResult> result = service.checkVictory(gameId, player1Id, player2Id);

        assertTrue(result.isPresent());
        assertEquals(player1Id, result.get().getWinnerId());
        verify(turnManager).transitionTo(gameId, TurnPhaseTypeEnum.GAME_OVER);
        assertEquals(GameStatusEnum.FINISHED, gameEntity.getGameState());
        verify(gameRepository, atLeast(2)).save(gameEntity);
        assertEquals(player1Id, gameEntity.getWinnerId());
        verify(turnManager).removeSession(gameId);
        assertNull(activeGamesField().get(gameId));
        assertNull(currentTurnPlayerField().get(gameId));
    }

    @Test
    void checkVictory_ShouldThrowWhenGameNotFound() {
        assertThrows(IllegalArgumentException.class,
                () -> service.checkVictory(gameId, player1Id, player2Id));
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  ensureAttackPhase (via executeAction with USE_ATTACK / SKIP_ATTACK)
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    void executeAction_UseAttack_WhenPhaseIsAttack_ShouldProceedDirectly() {
        addActiveGame(gameId, createActiveState(TurnPhaseTypeEnum.ATTACK));
        setCurrentTurnPlayer(gameId, player1Id);
        when(turnManager.getCurrentPhaseType(gameId)).thenReturn(TurnPhaseTypeEnum.ATTACK);
        ActionResult success = ActionResult.success();
        when(turnManager.handleAction(eq(gameId), any())).thenReturn(success);

        ActionResult result = service.executeAction(gameId, player1Id, ActionTypeEnum.USE_ATTACK);

        assertTrue(result.isSuccess());
    }

    @Test
    void executeAction_UseAttack_WhenPhaseIsOther_ShouldReturnFailure() {
        addActiveGame(gameId, createActiveState(TurnPhaseTypeEnum.DRAW));
        setCurrentTurnPlayer(gameId, player1Id);
        when(turnManager.getCurrentPhaseType(gameId)).thenReturn(TurnPhaseTypeEnum.DRAW);

        ActionResult result = service.executeAction(gameId, player1Id, ActionTypeEnum.USE_ATTACK);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("USE_ATTACK"));
    }

    @Test
    void executeAction_SkipAttack_WhenPhaseIsMain_ShouldExecuteEndTurnFirst() {
        addActiveGame(gameId, createActiveState(TurnPhaseTypeEnum.MAIN));
        setCurrentTurnPlayer(gameId, player1Id);
        when(turnManager.getCurrentPhaseType(gameId)).thenReturn(TurnPhaseTypeEnum.MAIN);
        ActionResult endTurnResult = ActionResult.success();
        ActionResult skipResult = ActionResult.success();
        when(turnManager.handleAction(eq(gameId), any()))
                .thenReturn(endTurnResult)
                .thenReturn(skipResult);

        ActionResult result = service.executeAction(gameId, player1Id, ActionTypeEnum.SKIP_ATTACK);

        assertTrue(result.isSuccess());
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  findLiveActiveGameId
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    void findLiveActiveGameId_WhenGameInMemory_ShouldReturnId() {
        GameEntity entity = GameEntity.builder()
                .id(gameId).player1Id(player1Id).player2Id(player2Id)
                .gameState(GameStatusEnum.ACTIVE).build();
        when(gameRepository.findOngoingGamesByPlayer(player1Id)).thenReturn(List.of(entity));
        addActiveGame(gameId, createActiveState(TurnPhaseTypeEnum.MAIN));

        Optional<UUID> result = service.findLiveActiveGameId(player1Id);

        assertTrue(result.isPresent());
        assertEquals(gameId, result.get());
    }

    @Test
    void findLiveActiveGameId_WhenGameNotInMemory_ShouldAbandonAndReturnEmpty() {
        GameEntity entity = GameEntity.builder()
                .id(gameId).player1Id(player1Id).player2Id(player2Id)
                .gameState(GameStatusEnum.ACTIVE).build();
        when(gameRepository.findOngoingGamesByPlayer(player1Id)).thenReturn(List.of(entity));
        when(gameRepository.save(any(GameEntity.class))).thenReturn(entity);
        // NOT adding to activeGames — simulates stale game

        Optional<UUID> result = service.findLiveActiveGameId(player1Id);

        assertTrue(result.isEmpty());
        verify(gameRepository).save(entity);
        assertEquals(GameStatusEnum.ABANDONED, entity.getGameState());
    }

    @Test
    void findLiveActiveGameId_WhenNoOngoingGames_ShouldReturnEmpty() {
        when(gameRepository.findOngoingGamesByPlayer(player1Id)).thenReturn(List.of());

        Optional<UUID> result = service.findLiveActiveGameId(player1Id);

        assertTrue(result.isEmpty());
    }

    @Test
    void playCardFromHand_GameNotActive_ShouldReturnFailure() {
        addActiveGame(gameId, new WaitingState());
        ActionResult result = service.playCardFromHand(gameId, player1Id, "card1", "target1", "BENCH");
        assertFalse(result.isSuccess());
        assertEquals("The game is not active", result.getMessage());
    }

    @Test
    void playCardFromHand_PlayerNotFound_ShouldReturnFailure() {
        ActiveState active = createActiveState(TurnPhaseTypeEnum.MAIN);
        addActiveGame(gameId, active);
        ActionResult result = service.playCardFromHand(gameId, UUID.randomUUID(), "card1", "target1", "BENCH");
        assertFalse(result.isSuccess());
        assertEquals("Player not found in the game", result.getMessage());
    }

    @Test
    void playCardFromHand_CardNotFound_ShouldReturnFailure() {
        ActiveState active = createActiveState(TurnPhaseTypeEnum.MAIN);
        addActiveGame(gameId, active);
        when(player1State.findInHandById("card1")).thenReturn(Optional.empty());
        ActionResult result = service.playCardFromHand(gameId, player1Id, "card1", "target1", "BENCH");
        assertFalse(result.isSuccess());
        assertEquals("Card not found in hand: card1", result.getMessage());
    }

    @Test
    void playCardFromHand_EnsureMainPhaseFails_ShouldReturnFailure() {
        ActiveState active = createActiveState(TurnPhaseTypeEnum.ATTACK);
        addActiveGame(gameId, active);
        setCurrentTurnPlayer(gameId, player1Id);
        PokemonCard card = mock(PokemonCard.class);
        when(player1State.findInHandById("card1")).thenReturn(Optional.of(card));
        when(turnManager.getCurrentPhaseType(gameId)).thenReturn(TurnPhaseTypeEnum.ATTACK);

        ActionResult result = service.playCardFromHand(gameId, player1Id, "card1", "target1", "BENCH");
        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("Cannot play cards in phase ATTACK"));
    }

    @Test
    void playCardFromHand_TrainerCardSupporter_ShouldExecuteSupporterAction() {
        ActiveState active = createActiveState(TurnPhaseTypeEnum.MAIN);
        addActiveGame(gameId, active);
        setCurrentTurnPlayer(gameId, player1Id);

        TrainerCard trainer = mock(TrainerCard.class);
        when(trainer.getTrainerType()).thenReturn(ar.edu.utn.frc.tup.piii.enums.TrainerTypeEnum.SUPPORTER);
        when(player1State.findInHandById("card1")).thenReturn(Optional.of(trainer));
        when(turnManager.getCurrentPhaseType(gameId)).thenReturn(TurnPhaseTypeEnum.MAIN);

        when(turnManager.handleAction(eq(gameId), any())).thenReturn(ActionResult.success());

        ActionResult result = service.playCardFromHand(gameId, player1Id, "card1", "target1", "BENCH");
        assertTrue(result.isSuccess());
    }

    @Test
    void playCardFromHand_TrainerCardStadium_ShouldExecuteStadiumAction() {
        ActiveState active = createActiveState(TurnPhaseTypeEnum.MAIN);
        addActiveGame(gameId, active);
        setCurrentTurnPlayer(gameId, player1Id);

        TrainerCard trainer = mock(TrainerCard.class);
        when(trainer.getTrainerType()).thenReturn(ar.edu.utn.frc.tup.piii.enums.TrainerTypeEnum.STADIUM);
        when(player1State.findInHandById("card1")).thenReturn(Optional.of(trainer));
        when(turnManager.getCurrentPhaseType(gameId)).thenReturn(TurnPhaseTypeEnum.MAIN);

        when(turnManager.handleAction(eq(gameId), any())).thenReturn(ActionResult.success());

        ActionResult result = service.playCardFromHand(gameId, player1Id, "card1", "target1", "BENCH");
        assertTrue(result.isSuccess());
    }

    @Test
    void playCardFromHand_TrainerCardTool_ShouldExecuteToolAction() {
        ActiveState active = createActiveState(TurnPhaseTypeEnum.MAIN);
        addActiveGame(gameId, active);
        setCurrentTurnPlayer(gameId, player1Id);

        TrainerCard trainer = mock(TrainerCard.class);
        when(trainer.getTrainerType()).thenReturn(ar.edu.utn.frc.tup.piii.enums.TrainerTypeEnum.TOOL);
        when(player1State.findInHandById("card1")).thenReturn(Optional.of(trainer));
        when(turnManager.getCurrentPhaseType(gameId)).thenReturn(TurnPhaseTypeEnum.MAIN);

        when(turnManager.handleAction(eq(gameId), any())).thenReturn(ActionResult.success());

        ActionResult result = service.playCardFromHand(gameId, player1Id, "card1", "target1", "BENCH");
        assertTrue(result.isSuccess());
    }

    @Test
    void playCardFromHand_TrainerCardItem_ShouldExecuteItemAction() {
        ActiveState active = createActiveState(TurnPhaseTypeEnum.MAIN);
        addActiveGame(gameId, active);
        setCurrentTurnPlayer(gameId, player1Id);

        TrainerCard trainer = mock(TrainerCard.class);
        when(trainer.getTrainerType()).thenReturn(ar.edu.utn.frc.tup.piii.enums.TrainerTypeEnum.ITEM);
        when(player1State.findInHandById("card1")).thenReturn(Optional.of(trainer));
        when(turnManager.getCurrentPhaseType(gameId)).thenReturn(TurnPhaseTypeEnum.MAIN);

        when(turnManager.handleAction(eq(gameId), any())).thenReturn(ActionResult.success());

        ActionResult result = service.playCardFromHand(gameId, player1Id, "card1", "target1", "BENCH");
        assertTrue(result.isSuccess());
    }

    @Test
    void playCardFromHand_PokemonStage1_ShouldExecuteEvolveAction() {
        ActiveState active = createActiveState(TurnPhaseTypeEnum.MAIN);
        addActiveGame(gameId, active);
        setCurrentTurnPlayer(gameId, player1Id);

        PokemonCard pokemon = mock(PokemonCard.class);
        when(pokemon.getSubtype()).thenReturn(PokemonStage.STAGE_1);
        when(player1State.findInHandById("card1")).thenReturn(Optional.of(pokemon));
        when(turnManager.getCurrentPhaseType(gameId)).thenReturn(TurnPhaseTypeEnum.MAIN);

        when(turnManager.handleAction(eq(gameId), any())).thenReturn(ActionResult.success());

        ActionResult result = service.playCardFromHand(gameId, player1Id, "card1", "target1", "BENCH");
        assertTrue(result.isSuccess());
    }

    @Test
    void playCardFromHand_EnergyZone_ShouldExecuteAttachEnergy() {
        ActiveState active = createActiveState(TurnPhaseTypeEnum.MAIN);
        addActiveGame(gameId, active);
        setCurrentTurnPlayer(gameId, player1Id);

        PokemonCard pokemon = mock(PokemonCard.class);
        when(player1State.findInHandById("card1")).thenReturn(Optional.of(pokemon));
        when(turnManager.getCurrentPhaseType(gameId)).thenReturn(TurnPhaseTypeEnum.MAIN);

        when(turnManager.handleAction(eq(gameId), any())).thenReturn(ActionResult.success());

        ActionResult result = service.playCardFromHand(gameId, player1Id, "card1", "target1", "ENERGY");
        assertTrue(result.isSuccess());
    }

    @Test
    void retreat_Success_ShouldExecuteRetreatAction() {
        ActiveState active = createActiveState(TurnPhaseTypeEnum.MAIN);
        addActiveGame(gameId, active);
        setCurrentTurnPlayer(gameId, player1Id);
        when(turnManager.getCurrentPhaseType(gameId)).thenReturn(TurnPhaseTypeEnum.MAIN);

        when(turnManager.handleAction(eq(gameId), any())).thenReturn(ActionResult.success());

        ActionResult result = service.retreat(gameId, player1Id, "benchCard");
        assertTrue(result.isSuccess());
    }

    @Test
    void validateAttack_GameNotActive_ShouldReturnFailure() {
        addActiveGame(gameId, new WaitingState());
        ActionResult result = service.validateAttack(gameId, player1Id, "Thund");
        assertFalse(result.isSuccess());
        assertEquals("The game is not active", result.getMessage());
    }

    @Test
    void validateAttack_NoActivePokemon_ShouldReturnFailure() {
        ActiveState active = createActiveState(TurnPhaseTypeEnum.MAIN);
        addActiveGame(gameId, active);
        when(player1State.getActivePokemon()).thenReturn(null);

        ActionResult result = service.validateAttack(gameId, player1Id, "Thund");
        assertFalse(result.isSuccess());
        assertEquals("You don't have an Active Pokémon to attack with", result.getMessage());
    }

    @Test
    void validateAttack_AttackNotFound_ShouldReturnFailure() {
        ActiveState active = createActiveState(TurnPhaseTypeEnum.MAIN);
        addActiveGame(gameId, active);
        PokemonCard activeP = mock(PokemonCard.class);
        when(player1State.getActivePokemon()).thenReturn(activeP);
        when(activeP.getAttacks()).thenReturn(List.of());

        ActionResult result = service.validateAttack(gameId, player1Id, "Thund");
        assertFalse(result.isSuccess());
        assertEquals("Attack not found: Thund", result.getMessage());
    }

    @Test
    void validateAttack_RuleValidatorFails_ShouldReturnFailure() {
        ActiveState active = createActiveState(TurnPhaseTypeEnum.MAIN);
        addActiveGame(gameId, active);
        PokemonCard activeP = mock(PokemonCard.class);
        when(player1State.getActivePokemon()).thenReturn(activeP);
        Attack attack = mock(Attack.class);
        when(attack.getName()).thenReturn("Thund");
        when(activeP.getAttacks()).thenReturn(List.of(attack));

        ValidationResult valRes = mock(ValidationResult.class);
        when(valRes.isValid()).thenReturn(false);
        when(valRes.getErrorMessage()).thenReturn("No energy");
        when(ruleValidator.validateAttack(activeP, attack)).thenReturn(valRes);

        ActionResult result = service.validateAttack(gameId, player1Id, "Thund");
        assertFalse(result.isSuccess());
        assertEquals("No energy", result.getMessage());
    }

    @Test
    void promoteActive_GameNotActive_ShouldReturnFailure() {
        addActiveGame(gameId, new WaitingState());
        ActionResult result = service.promoteActive(gameId, player1Id, "bench");
        assertFalse(result.isSuccess());
        assertEquals("The game is not active", result.getMessage());
    }

    @Test
    void promoteActive_PlayerNotFound_ShouldReturnFailure() {
        ActiveState active = createActiveState(TurnPhaseTypeEnum.MAIN);
        addActiveGame(gameId, active);
        ActionResult result = service.promoteActive(gameId, UUID.randomUUID(), "bench");
        assertFalse(result.isSuccess());
        assertEquals("Player not found in the game", result.getMessage());
    }

    @Test
    void promoteActive_AlreadyHasActive_ShouldReturnFailure() {
        ActiveState active = createActiveState(TurnPhaseTypeEnum.MAIN);
        addActiveGame(gameId, active);
        PokemonCard p = mock(PokemonCard.class);
        when(player1State.getActivePokemon()).thenReturn(p);

        ActionResult result = service.promoteActive(gameId, player1Id, "bench");
        assertFalse(result.isSuccess());
        assertEquals("You already have an Active Pokémon", result.getMessage());
    }

    @Test
    void promoteActive_BenchEmpty_ShouldReturnFailure() {
        ActiveState active = createActiveState(TurnPhaseTypeEnum.MAIN);
        addActiveGame(gameId, active);
        when(player1State.getActivePokemon()).thenReturn(null);
        when(player1State.getBench()).thenReturn(List.of());

        ActionResult result = service.promoteActive(gameId, player1Id, "bench");
        assertFalse(result.isSuccess());
        assertEquals("You have no Bench Pokémon to promote", result.getMessage());
    }

    @Test
    void promoteActive_ChosenNotFound_ShouldReturnFailure() {
        ActiveState active = createActiveState(TurnPhaseTypeEnum.MAIN);
        addActiveGame(gameId, active);
        when(player1State.getActivePokemon()).thenReturn(null);
        PokemonCard p = mock(PokemonCard.class);
        when(player1State.getBench()).thenReturn(List.of(p));
        when(player1State.findInPlayById("bench")).thenReturn(Optional.empty());

        ActionResult result = service.promoteActive(gameId, player1Id, "bench");
        assertFalse(result.isSuccess());
        assertEquals("Choose a Bench Pokémon to promote", result.getMessage());
    }

    @Test
    void promoteActive_PromotionFails_ShouldReturnFailure() {
        ActiveState active = createActiveState(TurnPhaseTypeEnum.MAIN);
        addActiveGame(gameId, active);
        when(player1State.getActivePokemon()).thenReturn(null);
        PokemonCard p = mock(PokemonCard.class);
        when(player1State.getBench()).thenReturn(List.of(p));
        when(player1State.findInPlayById("bench")).thenReturn(Optional.of(p));
        when(player1State.promoteFromBench(p)).thenReturn(false);

        ActionResult result = service.promoteActive(gameId, player1Id, "bench");
        assertFalse(result.isSuccess());
        assertEquals("Could not promote the Pokémon", result.getMessage());
    }

    @Test
    void promoteActive_Success_ShouldSucceed() {
        ActiveState active = createActiveState(TurnPhaseTypeEnum.MAIN);
        addActiveGame(gameId, active);
        when(player1State.getActivePokemon()).thenReturn(null);
        PokemonCard p = mock(PokemonCard.class);
        when(p.getId()).thenReturn("pikachu-id");
        when(p.getName()).thenReturn("Pikachu");
        when(player1State.getBench()).thenReturn(List.of(p));
        when(player1State.findInPlayById("bench")).thenReturn(Optional.of(p));
        when(player1State.promoteFromBench(p)).thenReturn(true);

        ActionResult result = service.promoteActive(gameId, player1Id, "bench");
        assertTrue(result.isSuccess());
    }

    @Test
    void chooseActiveAndStart_GameNotInSetup_ShouldReturnFailure() {
        addActiveGame(gameId, new WaitingState());
        ActionResult result = service.chooseActiveAndStart(gameId, player1Id, "card1");
        assertFalse(result.isSuccess());
        assertEquals("The game is not in setup phase", result.getMessage());
    }

    @Test
    void chooseActiveAndStart_PlayerNotFound_ShouldReturnFailure() {
        SetupState setup = new SetupState(gameId, Map.of());
        addActiveGame(gameId, setup);
        ActionResult result = service.chooseActiveAndStart(gameId, player1Id, "card1");
        assertFalse(result.isSuccess());
        assertEquals("Player not found in the game", result.getMessage());
    }

    @Test
    void chooseActiveAndStart_AlreadyChoseActive_ShouldReturnFailure() {
        SetupState setup = new SetupState(gameId, playerStateMap());
        addActiveGame(gameId, setup);
        PokemonCard p = mock(PokemonCard.class);
        when(player1State.getActivePokemon()).thenReturn(p);

        ActionResult result = service.chooseActiveAndStart(gameId, player1Id, "card1");
        assertFalse(result.isSuccess());
        assertEquals("You already chose your Active Pokémon", result.getMessage());
    }

    @Test
    void chooseActiveAndStart_NotBasic_ShouldReturnFailure() {
        SetupState setup = new SetupState(gameId, playerStateMap());
        addActiveGame(gameId, setup);
        when(player1State.getActivePokemon()).thenReturn(null);
        PokemonCard p = mock(PokemonCard.class);
        when(p.getSubtype()).thenReturn(PokemonStage.STAGE_1);
        when(player1State.findInHandById("card1")).thenReturn(Optional.of(p));

        ActionResult result = service.chooseActiveAndStart(gameId, player1Id, "card1");
        assertFalse(result.isSuccess());
        assertEquals("You must choose a Basic Pokémon from your hand", result.getMessage());
    }

    @Test
    void chooseActiveAndStart_SuccessBothConfirm_ShouldStart() {
        SetupState setup = new SetupState(gameId, playerStateMap());
        addActiveGame(gameId, setup);
        
        PokemonCard p = mock(PokemonCard.class);
        when(p.getSubtype()).thenReturn(PokemonStage.BASIC);
        when(p.getId()).thenReturn("pikachu-id");
        when(p.getName()).thenReturn("Pikachu");
        
        // First call returns null, second call (during confirm loop) returns p
        when(player1State.getActivePokemon()).thenReturn(null, p);

        PokemonCard p2Active = mock(PokemonCard.class);
        lenient().when(p2Active.getId()).thenReturn("p2-active-id");
        lenient().when(p2Active.getName()).thenReturn("P2 Active");
        when(player2State.getActivePokemon()).thenReturn(p2Active);

        when(player1State.findInHandById("card1")).thenReturn(Optional.of(p));

        lenient().when(gameRepository.findById(gameId)).thenReturn(Optional.of(gameEntity));

        ActionResult result = service.chooseActiveAndStart(gameId, player1Id, "card1");
        assertTrue(result.isSuccess());
    }

    @Test
    void abandonGame_GameNotFound_ShouldThrow() {
        when(gameRepository.findById(gameId)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.abandonGame(gameId, player1Id));
    }

    @Test
    void abandonGame_AlreadyFinished_ShouldReturnEarly() {
        gameEntity.setGameState(GameStatusEnum.FINISHED);
        when(gameRepository.findById(gameId)).thenReturn(Optional.of(gameEntity));
        service.abandonGame(gameId, player1Id);
        verify(gameRepository, never()).save(any());
    }

    @Test
    void abandonGame_PlayerNotBelong_ShouldThrow() {
        when(gameRepository.findById(gameId)).thenReturn(Optional.of(gameEntity));
        assertThrows(IllegalStateException.class, () -> service.abandonGame(gameId, UUID.randomUUID()));
    }

    @Test
    void abandonGame_P1Abandons_ShouldSucceed() {
        when(gameRepository.findById(gameId)).thenReturn(Optional.of(gameEntity));
        addActiveGame(gameId, new WaitingState());

        service.abandonGame(gameId, player1Id);

        assertEquals(GameStatusEnum.ABANDONED, gameEntity.getGameState());
        assertEquals(player2Id, gameEntity.getWinnerId());
        verify(gameRepository).save(gameEntity);
        verify(turnManager).removeSession(gameId);
    }

    @Test
    void abandonGame_P2Abandons_ShouldSucceed() {
        when(gameRepository.findById(gameId)).thenReturn(Optional.of(gameEntity));
        addActiveGame(gameId, new WaitingState());

        service.abandonGame(gameId, player2Id);

        assertEquals(GameStatusEnum.ABANDONED, gameEntity.getGameState());
        assertEquals(player1Id, gameEntity.getWinnerId());
        verify(gameRepository).save(gameEntity);
        verify(turnManager).removeSession(gameId);
    }

    @Test
    void isSoloGame_ShouldReturnCorrectly() {
        when(gameRepository.findById(gameId)).thenReturn(Optional.of(gameEntity));
        gameEntity.setPlayer2Id(GameBootstrapService.AI_OPPONENT_ID);
        assertTrue(service.isSoloGame(gameId));

        gameEntity.setPlayer2Id(player2Id);
        assertFalse(service.isSoloGame(gameId));

        when(gameRepository.findById(gameId)).thenReturn(Optional.empty());
        assertFalse(service.isSoloGame(gameId));
    }
}
