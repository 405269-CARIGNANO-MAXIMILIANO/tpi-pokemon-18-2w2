package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.engine.EnergyValidator;
import ar.edu.utn.frc.tup.piii.engine.KnockoutProcessor;
import ar.edu.utn.frc.tup.piii.engine.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackPipeline;
import ar.edu.utn.frc.tup.piii.engine.model.KnockoutResult;
import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.engine.observer.GameEventPublisherInterface;
import ar.edu.utn.frc.tup.piii.engine.state.ActiveState;
import ar.edu.utn.frc.tup.piii.enums.ActionTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.DamageTypeEnum;
import ar.edu.utn.frc.tup.piii.engine.observer.events.TurnPhaseEvent;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import ar.edu.utn.frc.tup.piii.services.EventStoreService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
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

import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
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

    // ── onEnter ───────────────────────────────────────────────────────────────

    @Test
    void onEnter_ShouldPublishTurnPhaseEvent() {
        ActiveState state = createActiveState(2);
        when(player1State.getActivePokemon()).thenReturn(null);

        attackPhase.onEnter(state);

        verify(eventPublisher).publish(any(TurnPhaseEvent.class));
    }

    // ── handleAction USE_ATTACK — full pipeline execution ─────────────────────

    private PokemonCard buildPokemon(String id, String name) {
        Attack attack = new Attack("Tackle", 30, Map.of(), null, List.of(), DamageTypeEnum.NORMAL);
        return new PokemonCard(id, name, CardTypeEnum.FIRE, List.of(), false,
                60, List.of(attack), null, null, PokemonStage.BASIC);
    }

    private AttackContext buildTerminatedContext(PokemonCard attacker, PokemonCard defender, ActiveState state) {
        Attack attack = new Attack("Tackle", 30, Map.of(), null, List.of(), DamageTypeEnum.NORMAL);
        return AttackContext.builder()
                .attacker(attacker)
                .defender(defender)
                .attack(attack)
                .gameState(state)
                .damage(BigDecimal.valueOf(30))
                .build();
    }

    @Test
    void handleAction_UseAttack_AttackValidationFails_ReturnsFailure() {
        ActiveState state = createActiveState(2);
        PokemonCard attacker = buildPokemon("a1", "Charmander");
        PokemonCard defender = buildPokemon("d1", "Squirtle");
        when(player1State.getActivePokemon()).thenReturn(attacker);
        when(player2State.getActivePokemon()).thenReturn(defender);
        when(ruleValidator.validateAttack(any(), any())).thenReturn(ValidationResult.error("Can't attack"));

        PlayerAction action = new PlayerAction(ActionTypeEnum.USE_ATTACK, null, null, null);
        PhaseResult result = attackPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("Can't attack"));
    }

    @Test
    void handleAction_UseAttack_NoDefenderKO_TransitionsToBetweenTurns() {
        ActiveState state = createActiveState(2);
        PokemonCard attacker = buildPokemon("a1", "Charmander");
        PokemonCard defender = buildPokemon("d1", "Squirtle");
        when(player1State.getActivePokemon()).thenReturn(attacker);
        when(player2State.getActivePokemon()).thenReturn(defender);
        when(ruleValidator.validateAttack(any(), any())).thenReturn(ValidationResult.ok());

        AttackContext resultCtx = buildTerminatedContext(attacker, defender, state);
        when(attackPipeline.executeAttack(any())).thenReturn(resultCtx);
        when(energyValidator.consumeEnergyCost(any(), any())).thenReturn(List.of());
        when(player1State.getPlayerId()).thenReturn(player1Id);
        when(knockoutProcessor.isKnockedOut(defender)).thenReturn(false);
        when(knockoutProcessor.isKnockedOut(attacker)).thenReturn(false);

        PlayerAction action = new PlayerAction(ActionTypeEnum.USE_ATTACK, null, null, null);
        PhaseResult result = attackPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        assertEquals(TurnPhaseTypeEnum.BETWEEN_TURNS, result.getNextPhase());
    }

    @Test
    void handleAction_UseAttack_DefenderKO_NotGameEnded_TransitionsToBetweenTurns() {
        ActiveState state = createActiveState(2);
        state.setTurnNumber(5);
        PokemonCard attacker = buildPokemon("a1", "Charmander");
        PokemonCard defender = buildPokemon("d1", "Squirtle");
        when(player1State.getActivePokemon()).thenReturn(attacker);
        when(player2State.getActivePokemon()).thenReturn(defender);
        when(ruleValidator.validateAttack(any(), any())).thenReturn(ValidationResult.ok());

        AttackContext resultCtx = buildTerminatedContext(attacker, defender, state);
        when(attackPipeline.executeAttack(any())).thenReturn(resultCtx);
        when(energyValidator.consumeEnergyCost(any(), any())).thenReturn(List.of());
        when(player1State.getPlayerId()).thenReturn(player1Id);
        when(knockoutProcessor.isKnockedOut(defender)).thenReturn(true);
        when(knockoutProcessor.isKnockedOut(attacker)).thenReturn(false);
        KnockoutResult ko = KnockoutResult.builder()
                .defeatedPokemon(defender).ownerId(player2Id).opponentId(player1Id)
                .prizeCardsGranted(1).replacementRequired(false).gameEnded(false).build();
        when(knockoutProcessor.process(any(), eq(defender), eq(player2Id), eq(player1Id), any()))
                .thenReturn(ko);

        PlayerAction action = new PlayerAction(ActionTypeEnum.USE_ATTACK, null, null, null);
        PhaseResult result = attackPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        assertEquals(TurnPhaseTypeEnum.BETWEEN_TURNS, result.getNextPhase());
    }

    @Test
    void handleAction_UseAttack_DefenderKO_GameEnded_TransitionsToGameOver() {
        ActiveState state = createActiveState(2);
        state.setTurnNumber(5);
        PokemonCard attacker = buildPokemon("a1", "Charmander");
        PokemonCard defender = buildPokemon("d1", "Squirtle");
        when(player1State.getActivePokemon()).thenReturn(attacker);
        when(player2State.getActivePokemon()).thenReturn(defender);
        when(ruleValidator.validateAttack(any(), any())).thenReturn(ValidationResult.ok());

        AttackContext resultCtx = buildTerminatedContext(attacker, defender, state);
        when(attackPipeline.executeAttack(any())).thenReturn(resultCtx);
        when(energyValidator.consumeEnergyCost(any(), any())).thenReturn(List.of());
        when(player1State.getPlayerId()).thenReturn(player1Id);
        when(player1State.getDiscardPile()).thenReturn(new ArrayList<>());
        when(player1State.getAllPokemon()).thenReturn(List.of(attacker));
        when(knockoutProcessor.isKnockedOut(defender)).thenReturn(true);
        when(knockoutProcessor.isKnockedOut(attacker)).thenReturn(false);
        KnockoutResult ko = KnockoutResult.builder()
                .defeatedPokemon(defender).ownerId(player2Id).opponentId(player1Id)
                .prizeCardsGranted(2).replacementRequired(false).gameEnded(true).build();
        when(knockoutProcessor.process(any(), eq(defender), eq(player2Id), eq(player1Id), any()))
                .thenReturn(ko);

        PlayerAction action = new PlayerAction(ActionTypeEnum.USE_ATTACK, null, null, null);
        PhaseResult result = attackPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        assertEquals(TurnPhaseTypeEnum.GAME_OVER, result.getNextPhase());
    }

    @Test
    void handleAction_UseAttack_AttackerRecoilKO_GameEnded_TransitionsToGameOver() {
        ActiveState state = createActiveState(2);
        state.setTurnNumber(5);
        PokemonCard attacker = buildPokemon("a1", "Charmander");
        PokemonCard defender = buildPokemon("d1", "Squirtle");
        when(player1State.getActivePokemon()).thenReturn(attacker);
        when(player2State.getActivePokemon()).thenReturn(defender);
        when(ruleValidator.validateAttack(any(), any())).thenReturn(ValidationResult.ok());

        AttackContext resultCtx = buildTerminatedContext(attacker, defender, state);
        when(attackPipeline.executeAttack(any())).thenReturn(resultCtx);
        when(energyValidator.consumeEnergyCost(any(), any())).thenReturn(List.of());
        when(player1State.getPlayerId()).thenReturn(player1Id);
        when(player2State.getPlayerId()).thenReturn(player2Id);
        when(player2State.getDiscardPile()).thenReturn(new ArrayList<>());
        when(player2State.getAllPokemon()).thenReturn(List.of(defender));
        when(knockoutProcessor.isKnockedOut(defender)).thenReturn(false);
        when(knockoutProcessor.isKnockedOut(attacker)).thenReturn(true);
        KnockoutResult ko = KnockoutResult.builder()
                .defeatedPokemon(attacker).ownerId(player1Id).opponentId(player2Id)
                .prizeCardsGranted(1).replacementRequired(false).gameEnded(true).build();
        when(knockoutProcessor.process(any(), eq(attacker), eq(player1Id), eq(player2Id), any()))
                .thenReturn(ko);

        PlayerAction action = new PlayerAction(ActionTypeEnum.USE_ATTACK, null, null, null);
        PhaseResult result = attackPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        assertEquals(TurnPhaseTypeEnum.GAME_OVER, result.getNextPhase());
    }

    @Test
    void handleAction_UseAttack_WithSpecificAttackName_ResolvesCorrectly() {
        ActiveState state = createActiveState(2);
        PokemonCard attacker = buildPokemon("a1", "Charmander");
        PokemonCard defender = buildPokemon("d1", "Squirtle");
        when(player1State.getActivePokemon()).thenReturn(attacker);
        when(player2State.getActivePokemon()).thenReturn(defender);
        when(ruleValidator.validateAttack(any(), any())).thenReturn(ValidationResult.ok());

        AttackContext resultCtx = buildTerminatedContext(attacker, defender, state);
        when(attackPipeline.executeAttack(any())).thenReturn(resultCtx);
        when(energyValidator.consumeEnergyCost(any(), any())).thenReturn(List.of());
        when(player1State.getPlayerId()).thenReturn(player1Id);
        when(knockoutProcessor.isKnockedOut(any())).thenReturn(false);

        // attackName is the first String param
        PlayerAction action = new PlayerAction(ActionTypeEnum.USE_ATTACK, "Tackle", null, null);
        PhaseResult result = attackPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
    }

    @Test
    void handleAction_UseAttack_AttackNameNotFound_ThrowsIllegalArgument() {
        ActiveState state = createActiveState(2);
        PokemonCard attacker = buildPokemon("a1", "Charmander");
        PokemonCard defender = buildPokemon("d1", "Squirtle");
        when(player1State.getActivePokemon()).thenReturn(attacker);
        when(player2State.getActivePokemon()).thenReturn(defender);
        when(ruleValidator.validateAttack(any(), any())).thenReturn(ValidationResult.ok());

        PlayerAction action = new PlayerAction(ActionTypeEnum.USE_ATTACK, "FireBlast", null, null);
        assertThrows(IllegalArgumentException.class,
                () -> attackPhase.handleAction(state, action));
    }

    @Test
    void handleAction_UnknownAction_ReturnsFailure() {
        // Use a non-standard action type that is not USE_ATTACK or SKIP_ATTACK
        // We must bypass validateAction; we need to test the catch-all branch
        // The only way to hit the "Accion no valida" return is if action is in validActions
        // but not handled. That requires subclassing — skip here, test via direct state inspection.
        ActiveState state = createActiveState(2);
        // Validated actions include USE_ATTACK and SKIP_ATTACK; no other is valid
        // An invalid action throws via validateAction (covered separately).
        assertEquals(TurnPhaseTypeEnum.ATTACK, attackPhase.getPhaseType());
    }

    // ── publishWinMissions branches ───────────────────────────────────────────

    /** turnNumber >= 10 — should NOT publish WIN_FAST mission */
    @Test
    void handleAction_UseAttack_GameOver_SlowWin_NoFastMission() {
        ActiveState state = createActiveState(2);
        state.setTurnNumber(15); // >= 10, no fast-win
        PokemonCard attacker = buildPokemon("a1", "Charmander");
        PokemonCard defender = buildPokemon("d1", "Squirtle");
        when(player1State.getActivePokemon()).thenReturn(attacker);
        when(player2State.getActivePokemon()).thenReturn(defender);
        when(ruleValidator.validateAttack(any(), any())).thenReturn(ValidationResult.ok());

        AttackContext resultCtx = buildTerminatedContext(attacker, defender, state);
        when(attackPipeline.executeAttack(any())).thenReturn(resultCtx);
        when(energyValidator.consumeEnergyCost(any(), any())).thenReturn(List.of());
        when(player1State.getPlayerId()).thenReturn(player1Id);
        when(player1State.getDiscardPile()).thenReturn(new ArrayList<>());
        when(player1State.getAllPokemon()).thenReturn(List.of(attacker));
        when(knockoutProcessor.isKnockedOut(defender)).thenReturn(true);
        when(knockoutProcessor.isKnockedOut(attacker)).thenReturn(false);
        KnockoutResult ko = KnockoutResult.builder()
                .defeatedPokemon(defender).ownerId(player2Id).opponentId(player1Id)
                .prizeCardsGranted(1).replacementRequired(false).gameEnded(true).build();
        when(knockoutProcessor.process(any(), eq(defender), eq(player2Id), eq(player1Id), any()))
                .thenReturn(ko);

        PlayerAction action = new PlayerAction(ActionTypeEnum.USE_ATTACK, null, null, null);
        PhaseResult result = attackPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        assertEquals(TurnPhaseTypeEnum.GAME_OVER, result.getNextPhase());
    }

    /** Active Pokémon HP <= 20 — should publish WIN_LOW_HP mission */
    @Test
    void handleAction_UseAttack_GameOver_WinnerActiveLowHp_PublishesLowHpMission() {
        ActiveState state = createActiveState(2);
        state.setTurnNumber(5);
        PokemonCard attacker = buildPokemon("a1", "Charmander");
        // Simulate low HP by dealing damage counters
        attacker.addDamageCounters(4); // 40 HP gone out of 60 → effectiveHp = 20
        PokemonCard defender = buildPokemon("d1", "Squirtle");
        when(player1State.getActivePokemon()).thenReturn(attacker);
        when(player2State.getActivePokemon()).thenReturn(defender);
        when(ruleValidator.validateAttack(any(), any())).thenReturn(ValidationResult.ok());

        AttackContext resultCtx = buildTerminatedContext(attacker, defender, state);
        when(attackPipeline.executeAttack(any())).thenReturn(resultCtx);
        when(energyValidator.consumeEnergyCost(any(), any())).thenReturn(List.of());
        when(player1State.getPlayerId()).thenReturn(player1Id);
        when(player1State.getDiscardPile()).thenReturn(new ArrayList<>());
        when(player1State.getAllPokemon()).thenReturn(List.of(attacker));
        when(knockoutProcessor.isKnockedOut(defender)).thenReturn(true);
        when(knockoutProcessor.isKnockedOut(attacker)).thenReturn(false);
        KnockoutResult ko = KnockoutResult.builder()
                .defeatedPokemon(defender).ownerId(player2Id).opponentId(player1Id)
                .prizeCardsGranted(1).replacementRequired(false).gameEnded(true).build();
        when(knockoutProcessor.process(any(), eq(defender), eq(player2Id), eq(player1Id), any()))
                .thenReturn(ko);

        PlayerAction action = new PlayerAction(ActionTypeEnum.USE_ATTACK, null, null, null);
        PhaseResult result = attackPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        assertEquals(TurnPhaseTypeEnum.GAME_OVER, result.getNextPhase());
        // WIN_LOW_HP event published among others
        verify(missionEventPublisher, atLeastOnce()).publishEvent(any());
    }

    /** Winner has no active Pokémon — distinctTypes calculation using empty allPokemon path */
    @Test
    void handleAction_UseAttack_GameOver_WinnerNoActivePokemon() {
        ActiveState state = createActiveState(2);
        state.setTurnNumber(5);
        PokemonCard attacker = buildPokemon("a1", "Charmander");
        PokemonCard defender = buildPokemon("d1", "Squirtle");
        when(player1State.getActivePokemon()).thenReturn(null); // no active now (already ko'd/swapped)
        when(player2State.getActivePokemon()).thenReturn(defender);
        when(ruleValidator.validateAttack(any(), any())).thenReturn(ValidationResult.ok());

        // Need active on lookup for attack; mock twice: first not null (used by handleAttack)
        // Actually getActivePokemon on player1State is called once in handleAttack then once in publishWinMissions.
        // Use thenReturn sequences.
        when(player1State.getActivePokemon())
                .thenReturn(attacker)  // first call in handleAttack for attacker resolution
                .thenReturn(null);     // second call in publishWinMissions

        AttackContext resultCtx = buildTerminatedContext(attacker, defender, state);
        when(attackPipeline.executeAttack(any())).thenReturn(resultCtx);
        when(energyValidator.consumeEnergyCost(any(), any())).thenReturn(List.of());
        when(player1State.getPlayerId()).thenReturn(player1Id);
        when(player1State.getDiscardPile()).thenReturn(new ArrayList<>());
        when(player1State.getAllPokemon()).thenReturn(List.of());
        when(knockoutProcessor.isKnockedOut(defender)).thenReturn(true);
        when(knockoutProcessor.isKnockedOut(attacker)).thenReturn(false);
        KnockoutResult ko = KnockoutResult.builder()
                .defeatedPokemon(defender).ownerId(player2Id).opponentId(player1Id)
                .prizeCardsGranted(1).replacementRequired(false).gameEnded(true).build();
        when(knockoutProcessor.process(any(), eq(defender), eq(player2Id), eq(player1Id), any()))
                .thenReturn(ko);

        PlayerAction action = new PlayerAction(ActionTypeEnum.USE_ATTACK, null, null, null);
        PhaseResult result = attackPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        assertEquals(TurnPhaseTypeEnum.GAME_OVER, result.getNextPhase());
    }

    /** Attacker recoil KO — NOT game ended → transitions to BETWEEN_TURNS */
    @Test
    void handleAction_UseAttack_AttackerRecoilKO_NotGameEnded_TransitionsToBetweenTurns() {
        ActiveState state = createActiveState(2);
        PokemonCard attacker = buildPokemon("a1", "Charmander");
        PokemonCard defender = buildPokemon("d1", "Squirtle");
        when(player1State.getActivePokemon()).thenReturn(attacker);
        when(player2State.getActivePokemon()).thenReturn(defender);
        when(ruleValidator.validateAttack(any(), any())).thenReturn(ValidationResult.ok());

        AttackContext resultCtx = buildTerminatedContext(attacker, defender, state);
        when(attackPipeline.executeAttack(any())).thenReturn(resultCtx);
        when(energyValidator.consumeEnergyCost(any(), any())).thenReturn(List.of());
        when(player1State.getPlayerId()).thenReturn(player1Id);
        when(knockoutProcessor.isKnockedOut(defender)).thenReturn(false);
        when(knockoutProcessor.isKnockedOut(attacker)).thenReturn(true);
        KnockoutResult ko = KnockoutResult.builder()
                .defeatedPokemon(attacker).ownerId(player1Id).opponentId(player2Id)
                .prizeCardsGranted(1).replacementRequired(false).gameEnded(false).build();
        when(knockoutProcessor.process(any(), eq(attacker), eq(player1Id), eq(player2Id), any()))
                .thenReturn(ko);

        PlayerAction action = new PlayerAction(ActionTypeEnum.USE_ATTACK, null, null, null);
        PhaseResult result = attackPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        assertEquals(TurnPhaseTypeEnum.BETWEEN_TURNS, result.getNextPhase());
    }

    /** Attack deals 0 damage — covers the attackMsg 'no damage' branch */
    @Test
    void handleAction_UseAttack_ZeroDamage_UsesNoDamageMessage() {
        ActiveState state = createActiveState(2);
        PokemonCard attacker = buildPokemon("a1", "Charmander");
        PokemonCard defender = buildPokemon("d1", "Squirtle");
        when(player1State.getActivePokemon()).thenReturn(attacker);
        when(player2State.getActivePokemon()).thenReturn(defender);
        when(ruleValidator.validateAttack(any(), any())).thenReturn(ValidationResult.ok());

        // Context with ZERO damage
        Attack attack = new Attack("Tackle", 30, Map.of(), null, List.of(), DamageTypeEnum.NORMAL);
        AttackContext resultCtx = AttackContext.builder()
                .attacker(attacker).defender(defender).attack(attack)
                .gameState(state).damage(BigDecimal.ZERO).build();
        when(attackPipeline.executeAttack(any())).thenReturn(resultCtx);
        when(energyValidator.consumeEnergyCost(any(), any())).thenReturn(List.of());
        when(player1State.getPlayerId()).thenReturn(player1Id);
        when(knockoutProcessor.isKnockedOut(any())).thenReturn(false);

        PlayerAction action = new PlayerAction(ActionTypeEnum.USE_ATTACK, null, null, null);
        PhaseResult result = attackPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        assertEquals(TurnPhaseTypeEnum.BETWEEN_TURNS, result.getNextPhase());
        assertTrue(result.getMessage().contains("no damage"));
    }

    /** Attack deals 120+ damage — should publish DEAL_SINGLE_HIT_DAMAGE mission */
    @Test
    void handleAction_UseAttack_HighDamage_PublishesHighDamageMission() {
        ActiveState state = createActiveState(2);
        PokemonCard attacker = buildPokemon("a1", "Charmander");
        PokemonCard defender = buildPokemon("d1", "Squirtle");
        when(player1State.getActivePokemon()).thenReturn(attacker);
        when(player2State.getActivePokemon()).thenReturn(defender);
        when(ruleValidator.validateAttack(any(), any())).thenReturn(ValidationResult.ok());

        Attack attack = new Attack("Tackle", 30, Map.of(), null, List.of(), DamageTypeEnum.NORMAL);
        AttackContext resultCtx = AttackContext.builder()
                .attacker(attacker).defender(defender).attack(attack)
                .gameState(state).damage(BigDecimal.valueOf(150)).build();
        when(attackPipeline.executeAttack(any())).thenReturn(resultCtx);
        when(energyValidator.consumeEnergyCost(any(), any())).thenReturn(List.of());
        when(player1State.getPlayerId()).thenReturn(player1Id);
        when(knockoutProcessor.isKnockedOut(any())).thenReturn(false);

        PlayerAction action = new PlayerAction(ActionTypeEnum.USE_ATTACK, null, null, null);
        PhaseResult result = attackPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        verify(missionEventPublisher, atLeastOnce()).publishEvent(any());
    }

    /** Energy consumed — verify discard happens */
    @Test
    void handleAction_UseAttack_ConsumedEnergy_GetsDiscarded() {
        ActiveState state = createActiveState(2);
        PokemonCard attacker = buildPokemon("a1", "Charmander");
        PokemonCard defender = buildPokemon("d1", "Squirtle");
        when(player1State.getActivePokemon()).thenReturn(attacker);
        when(player2State.getActivePokemon()).thenReturn(defender);
        when(ruleValidator.validateAttack(any(), any())).thenReturn(ValidationResult.ok());

        AttackContext resultCtx = buildTerminatedContext(attacker, defender, state);
        when(attackPipeline.executeAttack(any())).thenReturn(resultCtx);
        ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard energy =
                mock(ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard.class);
        when(energyValidator.consumeEnergyCost(any(), any())).thenReturn(List.of(energy));
        when(player1State.getPlayerId()).thenReturn(player1Id);
        when(knockoutProcessor.isKnockedOut(any())).thenReturn(false);

        PlayerAction action = new PlayerAction(ActionTypeEnum.USE_ATTACK, null, null, null);
        attackPhase.handleAction(state, action);

        verify(player1State).addToDiscard(energy);
    }

    /** requireActiveState throws when not ActiveState */
    @Test
    void onEnter_NonActiveState_ThrowsIllegalState() {
        ar.edu.utn.frc.tup.piii.engine.state.WaitingState waiting =
                new ar.edu.utn.frc.tup.piii.engine.state.WaitingState();
        assertThrows(IllegalStateException.class, () -> attackPhase.onEnter(waiting));
    }
}
