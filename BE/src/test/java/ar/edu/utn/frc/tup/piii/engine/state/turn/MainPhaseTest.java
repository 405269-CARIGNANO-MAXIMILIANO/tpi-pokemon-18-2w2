package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.engine.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.card.*;
import ar.edu.utn.frc.tup.piii.engine.state.ActiveState;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.EffectResult;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.TrainerEffectRegistry;
import ar.edu.utn.frc.tup.piii.enums.*;
import ar.edu.utn.frc.tup.piii.services.EventStoreService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MainPhaseTest {

    @Mock private RuleValidator ruleValidator;
    @Mock private EventStoreService eventStore;
    @Mock private ApplicationEventPublisher missionEventPublisher;
    @Mock private TrainerEffectRegistry trainerEffectRegistry;
    @Mock private PlayerGameState p1State;
    @Mock private PlayerGameState p2State;

    private MainPhase mainPhase;
    private UUID gameId;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        mainPhase = new MainPhase(ruleValidator, eventStore, missionEventPublisher, trainerEffectRegistry);
        gameId = UUID.randomUUID();
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        lenient().when(p1State.getPlayerId()).thenReturn(player1Id);
        lenient().when(p2State.getPlayerId()).thenReturn(player2Id);
    }

    private ActiveState createState(int turnNumber) {
        Map<UUID, PlayerGameState> states = new HashMap<>();
        states.put(player1Id, p1State);
        states.put(player2Id, p2State);
        ActiveState state = new ActiveState(gameId, states, TurnPhaseTypeEnum.MAIN);
        state.setTurnNumber(turnNumber);
        state.setCurrentTurnPlayerId(player1Id);
        return state;
    }

    private PokemonCard createPokemon(String id, String name, PokemonStage stage) {
        return new PokemonCard(id, name, CardTypeEnum.LIGHTNING, List.of(), false,
                100, List.of(), null, null, stage);
    }

    private EnergyCard createEnergy(String id) {
        return new EnergyCard(id, "Lightning Energy", List.of(), false,
                EnergyTypeEnum.LIGHTNING, List.of(EnergyTypeEnum.LIGHTNING), true);
    }

    private TrainerCard createTrainer(String id, String name) {
        return new TrainerCard(id, name, List.of(), false,
                TrainerTypeEnum.ITEM, "Draw 2 cards", false);
    }

    @Test
    void getPhaseType_ShouldReturnMain() {
        assertEquals(TurnPhaseTypeEnum.MAIN, mainPhase.getPhaseType());
    }

    @Test
    void getValidActions_ShouldContainAllMainPhaseActions() {
        ActiveState state = createState(2);
        Set<ActionTypeEnum> actions = mainPhase.getValidActions(state);
        assertTrue(actions.contains(ActionTypeEnum.PLAY_BASIC_POKEMON));
        assertTrue(actions.contains(ActionTypeEnum.EVOLVE_POKEMON));
        assertTrue(actions.contains(ActionTypeEnum.ATTACH_ENERGY));
        assertTrue(actions.contains(ActionTypeEnum.END_TURN));
        assertTrue(actions.contains(ActionTypeEnum.RETREAT_POKEMON));
    }

    @Test
    void onEnter_ShouldResetTurnFlags() {
        ActiveState state = createState(2);
        state.setEnergyAttachedThisTurn(true);
        state.setRetreatedThisTurn(true);
        state.setSupporterPlayedThisTurn(true);

        mainPhase.onEnter(state);

        assertFalse(state.isEnergyAttachedThisTurn());
        assertFalse(state.isRetreatedThisTurn());
        assertFalse(state.isSupporterPlayedThisTurn());
    }

    @Test
    void handleAction_EndTurn_ShouldTransitionToAttack() {
        ActiveState state = createState(2);
        PlayerAction action = new PlayerAction(ActionTypeEnum.END_TURN);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        assertEquals(TurnPhaseTypeEnum.ATTACK, result.getNextPhase());
    }

    @Test
    void handleAction_UseAbility_ShouldReturnSuccess() {
        ActiveState state = createState(2);
        PlayerAction action = new PlayerAction(ActionTypeEnum.USE_ABILITY);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
    }

    @Test
    void handleAction_PlayBasicPokemon_CardNotFound_ShouldReturnFailure() {
        ActiveState state = createState(2);
        when(p1State.findInHandById(anyString())).thenReturn(Optional.empty());
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_BASIC_POKEMON, null, "card-1", null);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("Carta no encontrada"));
    }

    @Test
    void handleAction_PlayBasicPokemon_NotBasic_ShouldReturnFailure() {
        ActiveState state = createState(2);
        PokemonCard stage1 = createPokemon("p1", "Raichu", PokemonStage.STAGE_1);
        when(p1State.findInHandById("p1")).thenReturn(Optional.of(stage1));
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_BASIC_POKEMON, null, "p1", null);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("Básicos"));
    }

    @Test
    void handleAction_PlayBasicPokemon_BenchFull_ShouldReturnFailure() {
        ActiveState state = createState(2);
        PokemonCard basic = createPokemon("p1", "Pikachu", PokemonStage.BASIC);
        when(p1State.findInHandById("p1")).thenReturn(Optional.of(basic));
        when(p1State.addToBench(basic)).thenReturn(false);
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_BASIC_POKEMON, null, "p1", null);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("Banca está llena"));
    }

    @Test
    void handleAction_PlayBasicPokemon_Success() {
        ActiveState state = createState(2);
        PokemonCard basic = createPokemon("p1", "Pikachu", PokemonStage.BASIC);
        when(p1State.findInHandById("p1")).thenReturn(Optional.of(basic));
        when(p1State.addToBench(basic)).thenReturn(true);
        when(p1State.getBench()).thenReturn(List.of(basic));
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_BASIC_POKEMON, null, "p1", null);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
    }

    @Test
    void handleAction_AttachEnergy_LimitReached_ShouldFail() {
        ActiveState state = createState(2);
        state.setEnergyAttachedThisTurn(true);
        when(ruleValidator.validateAttachEnergy(true))
                .thenReturn(ValidationResult.error("Already attached"));
        PlayerAction action = new PlayerAction(ActionTypeEnum.ATTACH_ENERGY, null, "e1", null);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
    }

    @Test
    void handleAction_AttachEnergy_NotEnergyCard_ShouldFail() {
        ActiveState state = createState(2);
        when(ruleValidator.validateAttachEnergy(false)).thenReturn(ValidationResult.ok());
        PokemonCard pokCard = createPokemon("p1", "Pikachu", PokemonStage.BASIC);
        when(p1State.findInHandById("e1")).thenReturn(Optional.of(pokCard));
        PlayerAction action = new PlayerAction(ActionTypeEnum.ATTACH_ENERGY, null, "e1", null);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("no es una Energía"));
    }

    @Test
    void handleAction_AttachEnergy_NoTarget_ShouldFail() {
        ActiveState state = createState(2);
        when(ruleValidator.validateAttachEnergy(false)).thenReturn(ValidationResult.ok());
        EnergyCard energy = createEnergy("e1");
        when(p1State.findInHandById("e1")).thenReturn(Optional.of(energy));
        when(p1State.getActivePokemon()).thenReturn(null);
        // targetId is null → resolveTargetOrActive → getActivePokemon → null
        PlayerAction action = new PlayerAction(ActionTypeEnum.ATTACH_ENERGY, null, "e1", null);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("No hay Pokémon"));
    }

    @Test
    void handleAction_AttachEnergy_Success() {
        ActiveState state = createState(2);
        when(ruleValidator.validateAttachEnergy(false)).thenReturn(ValidationResult.ok());
        EnergyCard energy = createEnergy("e1");
        PokemonCard target = createPokemon("p1", "Pikachu", PokemonStage.BASIC);
        when(p1State.findInHandById("e1")).thenReturn(Optional.of(energy));
        when(p1State.getActivePokemon()).thenReturn(target);
        PlayerAction action = new PlayerAction(ActionTypeEnum.ATTACH_ENERGY, null, "e1", null);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        assertTrue(state.isEnergyAttachedThisTurn());
    }

    @Test
    void handleAction_PlaySupporterTrainer_LimitReached_ShouldFail() {
        ActiveState state = createState(2);
        state.setSupporterPlayedThisTurn(true);
        when(ruleValidator.validateSupporter(true))
                .thenReturn(ValidationResult.error("Already played supporter"));
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_SUPPORTER_TRAINER, null, "t1", null);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
    }

    @Test
    void handleAction_PlaySupporterTrainer_NotTrainerCard_ShouldFail() {
        ActiveState state = createState(2);
        when(ruleValidator.validateSupporter(false)).thenReturn(ValidationResult.ok());
        PokemonCard pokCard = createPokemon("t1", "Pikachu", PokemonStage.BASIC);
        when(p1State.findInHandById("t1")).thenReturn(Optional.of(pokCard));
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_SUPPORTER_TRAINER, null, "t1", null);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
    }

    @Test
    void handleAction_PlayItemTrainer_Success() {
        ActiveState state = createState(2);
        TrainerCard trainer = createTrainer("t1", "Potion");
        when(p1State.findInHandById("t1")).thenReturn(Optional.of(trainer));
        when(trainerEffectRegistry.find("Potion")).thenReturn(Optional.empty());
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_ITEM_TRAINER, null, "t1", null);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        verify(p1State).removeFromHand(trainer);
        verify(p1State).addToDiscard(trainer);
    }

    @Test
    void handleAction_RetreatPokemon_AlreadyRetreated_ShouldFail() {
        ActiveState state = createState(2);
        state.setRetreatedThisTurn(true);
        when(ruleValidator.validateRetreatAction(true))
                .thenReturn(ValidationResult.error("Already retreated"));
        PlayerAction action = new PlayerAction(ActionTypeEnum.RETREAT_POKEMON);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
    }

    @Test
    void handleAction_RetreatPokemon_NoActivePokemon_ShouldFail() {
        ActiveState state = createState(2);
        when(ruleValidator.validateRetreatAction(false)).thenReturn(ValidationResult.ok());
        when(p1State.getActivePokemon()).thenReturn(null);
        PlayerAction action = new PlayerAction(ActionTypeEnum.RETREAT_POKEMON);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("No hay Pokémon Activo"));
    }

    @Test
    void handleAction_RetreatPokemon_StatusPreventsRetreat_ShouldFail() {
        ActiveState state = createState(2);
        PokemonCard active = createPokemon("p1", "Pikachu", PokemonStage.BASIC);
        when(ruleValidator.validateRetreatAction(false)).thenReturn(ValidationResult.ok());
        when(p1State.getActivePokemon()).thenReturn(active);
        when(ruleValidator.validateRetreat(active)).thenReturn(ValidationResult.error("Paralyzed"));
        PlayerAction action = new PlayerAction(ActionTypeEnum.RETREAT_POKEMON);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
    }

    @Test
    void handleAction_RetreatPokemon_NoBenchPokemon_ShouldFail() {
        ActiveState state = createState(2);
        PokemonCard active = createPokemon("p1", "Pikachu", PokemonStage.BASIC);
        when(ruleValidator.validateRetreatAction(false)).thenReturn(ValidationResult.ok());
        when(p1State.getActivePokemon()).thenReturn(active);
        when(ruleValidator.validateRetreat(active)).thenReturn(ValidationResult.ok());
        when(p1State.getBench()).thenReturn(List.of());
        PlayerAction action = new PlayerAction(ActionTypeEnum.RETREAT_POKEMON);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
    }

    @Test
    void handleAction_EvolvePokemon_CardNotInHand_ShouldFail() {
        ActiveState state = createState(2);
        when(p1State.findInHandById("ev1")).thenReturn(Optional.empty());
        PlayerAction action = new PlayerAction(ActionTypeEnum.EVOLVE_POKEMON, null, "ev1", "base1");

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("Fase 1 o 2"));
    }

    @Test
    void handleAction_EvolvePokemon_IsBasic_ShouldFail() {
        ActiveState state = createState(2);
        PokemonCard basic = createPokemon("ev1", "Pikachu", PokemonStage.BASIC);
        when(p1State.findInHandById("ev1")).thenReturn(Optional.of(basic));
        PlayerAction action = new PlayerAction(ActionTypeEnum.EVOLVE_POKEMON, null, "ev1", "base1");

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("Fase 1 o 2"));
    }

    @Test
    void handleAction_EvolvePokemon_TargetNotFound_ShouldFail() {
        ActiveState state = createState(2);
        PokemonCard stage1 = createPokemon("ev1", "Raichu", PokemonStage.STAGE_1);
        when(p1State.findInHandById("ev1")).thenReturn(Optional.of(stage1));
        when(p1State.findInPlayById("base1")).thenReturn(Optional.empty());
        PlayerAction action = new PlayerAction(ActionTypeEnum.EVOLVE_POKEMON, null, "ev1", "base1");

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("no encontrado en juego"));
    }

    @Test
    void handleAction_EvolvePokemon_WrongStage_ShouldFail() {
        ActiveState state = createState(2);
        PokemonCard stage2 = createPokemon("ev1", "Raichu", PokemonStage.STAGE_2);
        PokemonCard basic = createPokemon("base1", "Pikachu", PokemonStage.BASIC);
        when(p1State.findInHandById("ev1")).thenReturn(Optional.of(stage2));
        when(p1State.findInPlayById("base1")).thenReturn(Optional.of(basic));
        PlayerAction action = new PlayerAction(ActionTypeEnum.EVOLVE_POKEMON, null, "ev1", "base1");

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("no evoluciona directamente"));
    }

    @Test
    void handleAction_PlayStadiumTrainer_NoPreviousStadium_Success() {
        ActiveState state = createState(2);
        TrainerCard stadium = new TrainerCard("s1", "Chaos Tower", List.of(), false,
                TrainerTypeEnum.STADIUM, "Effect here", false);
        when(p1State.findInHandById("s1")).thenReturn(Optional.of(stadium));
        when(trainerEffectRegistry.find("Chaos Tower")).thenReturn(Optional.empty());
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_STADIUM_TRAINER, null, "s1", null);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        assertEquals(stadium, state.getStadiumCard());
    }

    @Test
    void handleAction_PlayStadiumTrainer_WithPreviousStadium_DiscardsOld() {
        ActiveState state = createState(2);
        TrainerCard oldStadium = new TrainerCard("s0", "Old Stadium", List.of(), false,
                TrainerTypeEnum.STADIUM, "Old effect", false);
        state.setStadiumCard(oldStadium);
        TrainerCard newStadium = new TrainerCard("s1", "New Stadium", List.of(), false,
                TrainerTypeEnum.STADIUM, "New effect", false);
        when(p1State.findInHandById("s1")).thenReturn(Optional.of(newStadium));
        when(trainerEffectRegistry.find("New Stadium")).thenReturn(Optional.empty());
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_STADIUM_TRAINER, null, "s1", null);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        verify(p1State).addToDiscard(oldStadium);
        assertEquals(newStadium, state.getStadiumCard());
    }

    @Test
    void handleAction_PlayToolTrainer_NoTarget_ShouldFail() {
        ActiveState state = createState(2);
        TrainerCard tool = new TrainerCard("tool1", "Rocky Helmet", List.of(), false,
                TrainerTypeEnum.TOOL, "Reflect damage", false);
        when(p1State.findInHandById("tool1")).thenReturn(Optional.of(tool));
        when(p1State.getActivePokemon()).thenReturn(null);
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_TOOL_TRAINER, null, "tool1", null);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("No hay Pokémon objetivo"));
    }

    @Test
    void handleAction_PlayToolTrainer_AlreadyHasTool_ShouldFail() {
        ActiveState state = createState(2);
        TrainerCard tool = new TrainerCard("tool1", "Rocky Helmet", List.of(), false,
                TrainerTypeEnum.TOOL, "Reflect damage", false);
        PokemonCard target = createPokemon("p1", "Pikachu", PokemonStage.BASIC);
        when(p1State.findInHandById("tool1")).thenReturn(Optional.of(tool));
        when(p1State.getActivePokemon()).thenReturn(target);
        when(ruleValidator.validateTool(target)).thenReturn(ValidationResult.error("Already has tool"));
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_TOOL_TRAINER, null, "tool1", null);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
    }

    @Test
    void handleAction_PlayToolTrainer_Success() {
        ActiveState state = createState(2);
        TrainerCard tool = new TrainerCard("tool1", "Rocky Helmet", List.of(), false,
                TrainerTypeEnum.TOOL, "Reflect damage", false);
        PokemonCard target = createPokemon("p1", "Pikachu", PokemonStage.BASIC);
        when(p1State.findInHandById("tool1")).thenReturn(Optional.of(tool));
        when(p1State.getActivePokemon()).thenReturn(target);
        when(ruleValidator.validateTool(target)).thenReturn(ValidationResult.ok());
        when(trainerEffectRegistry.find("Rocky Helmet")).thenReturn(Optional.empty());
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_TOOL_TRAINER, null, "tool1", null);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        verify(p1State).removeFromHand(tool);
    }

    @Test
    void handleAction_InvalidAction_ShouldThrowException() {
        ActiveState state = createState(2);
        // DRAW_CARD is not a valid MainPhase action
        PlayerAction action = new PlayerAction(ActionTypeEnum.DRAW_CARD);
        assertThrows(IllegalArgumentException.class,
                () -> mainPhase.handleAction(state, action));
    }

    // ── EvolvePokemon — additional branches ───────────────────────────────────

    @Test
    void handleAction_EvolvePokemon_EvolvesFromMismatch_ShouldFail() {
        ActiveState state = createState(2);
        // stage1 claims to evolve from "Bulbasaur", but target is "Pikachu"
        PokemonCard stage1 = new PokemonCard("ev1", "Ivysaur", CardTypeEnum.LIGHTNING, List.of(), false,
                100, List.of(), null, null, PokemonStage.STAGE_1);
        stage1.setEvolvesFrom("Bulbasaur");
        PokemonCard base = createPokemon("base1", "Pikachu", PokemonStage.BASIC);
        when(p1State.findInHandById("ev1")).thenReturn(Optional.of(stage1));
        when(p1State.findInPlayById("base1")).thenReturn(Optional.of(base));
        PlayerAction action = new PlayerAction(ActionTypeEnum.EVOLVE_POKEMON, null, "ev1", "base1");

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("evolves from"));
    }

    @Test
    void handleAction_EvolvePokemon_RuleValidatorRejects_ShouldFail() {
        ActiveState state = createState(2);
        PokemonCard stage1 = createPokemon("ev1", "Raichu", PokemonStage.STAGE_1);
        PokemonCard base = createPokemon("base1", "Pikachu", PokemonStage.BASIC);
        when(p1State.findInHandById("ev1")).thenReturn(Optional.of(stage1));
        when(p1State.findInPlayById("base1")).thenReturn(Optional.of(base));
        when(ruleValidator.validateEvolve(base, 2)).thenReturn(ValidationResult.error("Too early to evolve"));
        PlayerAction action = new PlayerAction(ActionTypeEnum.EVOLVE_POKEMON, null, "ev1", "base1");

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("Too early to evolve"));
    }

    @Test
    void handleAction_EvolvePokemon_EvolveReturnsFalse_ShouldFail() {
        ActiveState state = createState(2);
        PokemonCard stage1 = createPokemon("ev1", "Raichu", PokemonStage.STAGE_1);
        PokemonCard base = createPokemon("base1", "Pikachu", PokemonStage.BASIC);
        when(p1State.findInHandById("ev1")).thenReturn(Optional.of(stage1));
        when(p1State.findInPlayById("base1")).thenReturn(Optional.of(base));
        when(ruleValidator.validateEvolve(base, 2)).thenReturn(ValidationResult.ok());
        when(p1State.evolve(base, stage1)).thenReturn(false);
        PlayerAction action = new PlayerAction(ActionTypeEnum.EVOLVE_POKEMON, null, "ev1", "base1");

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("No se pudo evolucionar"));
    }

    @Test
    void handleAction_EvolvePokemon_Stage1ToStage2_Success() {
        ActiveState state = createState(2);
        PokemonCard stage2 = createPokemon("ev2", "Venusaur", PokemonStage.STAGE_2);
        PokemonCard stage1 = createPokemon("base1", "Ivysaur", PokemonStage.STAGE_1);
        when(p1State.findInHandById("ev2")).thenReturn(Optional.of(stage2));
        when(p1State.findInPlayById("base1")).thenReturn(Optional.of(stage1));
        when(ruleValidator.validateEvolve(stage1, 2)).thenReturn(ValidationResult.ok());
        when(p1State.evolve(stage1, stage2)).thenReturn(true);
        when(trainerEffectRegistry.find(anyString())).thenReturn(Optional.empty());
        PlayerAction action = new PlayerAction(ActionTypeEnum.EVOLVE_POKEMON, null, "ev2", "base1");

        PhaseResult result = mainPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        verify(missionEventPublisher, atLeastOnce()).publishEvent(any());
    }

    // ── PlaySupporterTrainer — success path ───────────────────────────────────

    @Test
    void handleAction_PlaySupporterTrainer_Success_SetsSupporterFlag() {
        ActiveState state = createState(2);
        when(ruleValidator.validateSupporter(false)).thenReturn(ValidationResult.ok());
        TrainerCard supporter = createTrainer("t1", "Professor's Research");
        when(p1State.findInHandById("t1")).thenReturn(Optional.of(supporter));
        when(trainerEffectRegistry.find("Professor's Research")).thenReturn(Optional.empty());
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_SUPPORTER_TRAINER, null, "t1", null);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        assertTrue(state.isSupporterPlayedThisTurn());
    }

    // ── PlayStadiumTrainer — non-trainer card ─────────────────────────────────

    @Test
    void handleAction_PlayStadiumTrainer_NotTrainerCard_ShouldFail() {
        ActiveState state = createState(2);
        PokemonCard pokemon = createPokemon("p1", "Pikachu", PokemonStage.BASIC);
        when(p1State.findInHandById("p1")).thenReturn(Optional.of(pokemon));
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_STADIUM_TRAINER, null, "p1", null);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("no es un Estadio"));
    }

    // ── PlayToolTrainer — with targetId resolution ────────────────────────────

    @Test
    void handleAction_PlayToolTrainer_WithExplicitTarget_Success() {
        ActiveState state = createState(2);
        TrainerCard tool = new TrainerCard("tool1", "Rocky Helmet", List.of(), false,
                TrainerTypeEnum.TOOL, "Reflect damage", false);
        PokemonCard target = createPokemon("p2", "Raichu", PokemonStage.BASIC);
        when(p1State.findInHandById("tool1")).thenReturn(Optional.of(tool));
        // When targetId is provided and found via findInPlayById
        when(p1State.findInPlayById("p2")).thenReturn(Optional.of(target));
        when(ruleValidator.validateTool(target)).thenReturn(ValidationResult.ok());
        when(trainerEffectRegistry.find("Rocky Helmet")).thenReturn(Optional.empty());
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_TOOL_TRAINER, null, "tool1", "p2");

        PhaseResult result = mainPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
    }

    // ── AttachEnergy — with targetId resolution ───────────────────────────────

    @Test
    void handleAction_AttachEnergy_WithTargetId_AttachesToTarget() {
        ActiveState state = createState(2);
        when(ruleValidator.validateAttachEnergy(false)).thenReturn(ValidationResult.ok());
        EnergyCard energy = createEnergy("e1");
        PokemonCard target = createPokemon("p2", "Raichu", PokemonStage.BASIC);
        when(p1State.findInHandById("e1")).thenReturn(Optional.of(energy));
        when(p1State.findInPlayById("p2")).thenReturn(Optional.of(target));
        PlayerAction action = new PlayerAction(ActionTypeEnum.ATTACH_ENERGY, null, "e1", "p2");

        PhaseResult result = mainPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        assertTrue(state.isEnergyAttachedThisTurn());
    }

    // ── RetreatPokemon — with replacement from targetId ───────────────────────

    @Test
    void handleAction_RetreatPokemon_WithTargetId_NotOnBench_ShouldFail() {
        ActiveState state = createState(2);
        PokemonCard active = createPokemon("p1", "Pikachu", PokemonStage.BASIC);
        PokemonCard benchPokemon = createPokemon("p2", "Raichu", PokemonStage.BASIC);
        when(ruleValidator.validateRetreatAction(false)).thenReturn(ValidationResult.ok());
        when(p1State.getActivePokemon()).thenReturn(active);
        when(ruleValidator.validateRetreat(active)).thenReturn(ValidationResult.ok());
        // findInPlayById finds p2 but getBench doesn't contain it
        when(p1State.findInPlayById("p2")).thenReturn(Optional.of(benchPokemon));
        when(p1State.getBench()).thenReturn(List.of()); // empty bench → not on bench
        PlayerAction action = new PlayerAction(ActionTypeEnum.RETREAT_POKEMON, null, null, "p2");

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("Banca"));
    }

    @Test
    void handleAction_RetreatPokemon_WithRetreatCost_InsufficientEnergy_ShouldFail() {
        ActiveState state = createState(2);
        PokemonCard active = createPokemon("p1", "Pikachu", PokemonStage.BASIC);
        active.setRetreatCost(2); // Needs 2 energy to retreat
        PokemonCard bench = createPokemon("p2", "Raichu", PokemonStage.BASIC);
        when(ruleValidator.validateRetreatAction(false)).thenReturn(ValidationResult.ok());
        when(p1State.getActivePokemon()).thenReturn(active);
        when(ruleValidator.validateRetreat(active)).thenReturn(ValidationResult.ok());
        when(p1State.getBench()).thenReturn(List.of(bench));
        PlayerAction action = new PlayerAction(ActionTypeEnum.RETREAT_POKEMON);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("insuficiente") || result.getMessage().contains("Energía"));
    }

    @Test
    void handleAction_RetreatPokemon_RetreatsActiveReturnsFalse_ShouldFail() {
        ActiveState state = createState(2);
        PokemonCard active = createPokemon("p1", "Pikachu", PokemonStage.BASIC);
        PokemonCard bench = createPokemon("p2", "Raichu", PokemonStage.BASIC);
        when(ruleValidator.validateRetreatAction(false)).thenReturn(ValidationResult.ok());
        when(p1State.getActivePokemon()).thenReturn(active);
        when(ruleValidator.validateRetreat(active)).thenReturn(ValidationResult.ok());
        when(p1State.getBench()).thenReturn(List.of(bench));
        when(p1State.retreatActive(bench, 0)).thenReturn(false);
        PlayerAction action = new PlayerAction(ActionTypeEnum.RETREAT_POKEMON);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("No se pudo retirar"));
    }

    @Test
    void handleAction_RetreatPokemon_FairyGardenStadium_ZeroRetreatCost() {
        ActiveState state = createState(2);
        // Set a Fairy Garden stadium
        TrainerCard fairyGarden = new TrainerCard("fg", "Fairy Garden", List.of(), false,
                TrainerTypeEnum.STADIUM, "Fairy Garden effect", false);
        state.setStadiumCard(fairyGarden);

        PokemonCard active = createPokemon("p1", "Togekiss", PokemonStage.BASIC);
        active.setRetreatCost(3); // High cost but Fairy Garden makes it free for Fairy types
        EnergyCard fairyEnergy = new EnergyCard("fe1", "Fairy Energy", List.of(), false,
                ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum.FAIRY,
                List.of(ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum.FAIRY), true);
        active.attachEnergy(fairyEnergy);

        PokemonCard bench = createPokemon("p2", "Raichu", PokemonStage.BASIC);
        when(ruleValidator.validateRetreatAction(false)).thenReturn(ValidationResult.ok());
        when(p1State.getActivePokemon()).thenReturn(active);
        when(ruleValidator.validateRetreat(active)).thenReturn(ValidationResult.ok());
        when(p1State.getBench()).thenReturn(List.of(bench));
        when(p1State.retreatActive(bench, 0)).thenReturn(true);
        PlayerAction action = new PlayerAction(ActionTypeEnum.RETREAT_POKEMON);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        assertTrue(state.isRetreatedThisTurn());
    }

    // ── PlayBasicPokemon — mission events ─────────────────────────────────────

    @Test
    void handleAction_PlayBasicPokemon_LightningType_PublishesLightningMission() {
        ActiveState state = createState(2);
        PokemonCard lightning = new PokemonCard("p1", "Pikachu", CardTypeEnum.LIGHTNING, List.of(), false,
                60, List.of(), null, null, PokemonStage.BASIC);
        when(p1State.findInHandById("p1")).thenReturn(Optional.of(lightning));
        when(p1State.addToBench(lightning)).thenReturn(true);
        when(p1State.getBench()).thenReturn(List.of(lightning));
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_BASIC_POKEMON, null, "p1", null);

        mainPhase.handleAction(state, action);

        verify(missionEventPublisher, atLeastOnce()).publishEvent(any());
    }

    @Test
    void handleAction_PlayBasicPokemon_FireType_PublishesFireMission() {
        ActiveState state = createState(2);
        PokemonCard fire = new PokemonCard("p1", "Charmander", CardTypeEnum.FIRE, List.of(), false,
                60, List.of(), null, null, PokemonStage.BASIC);
        when(p1State.findInHandById("p1")).thenReturn(Optional.of(fire));
        when(p1State.addToBench(fire)).thenReturn(true);
        when(p1State.getBench()).thenReturn(List.of(fire));
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_BASIC_POKEMON, null, "p1", null);

        mainPhase.handleAction(state, action);

        verify(missionEventPublisher, atLeastOnce()).publishEvent(any());
    }

    @Test
    void handleAction_PlayBasicPokemon_WaterType_PublishesWaterMission() {
        ActiveState state = createState(2);
        PokemonCard water = new PokemonCard("p1", "Squirtle", CardTypeEnum.WATER, List.of(), false,
                60, List.of(), null, null, PokemonStage.BASIC);
        when(p1State.findInHandById("p1")).thenReturn(Optional.of(water));
        when(p1State.addToBench(water)).thenReturn(true);
        when(p1State.getBench()).thenReturn(List.of(water));
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_BASIC_POKEMON, null, "p1", null);

        mainPhase.handleAction(state, action);

        verify(missionEventPublisher, atLeastOnce()).publishEvent(any());
    }

    @Test
    void handleAction_PlayBasicPokemon_ExPokemon_PublishesExMission() {
        ActiveState state = createState(2);
        PokemonCard exPokemon = new PokemonCard("p1", "PikachuEX", CardTypeEnum.LIGHTNING, List.of(), false,
                200, List.of(), null, null, PokemonStage.BASIC, true, false);
        when(p1State.findInHandById("p1")).thenReturn(Optional.of(exPokemon));
        when(p1State.addToBench(exPokemon)).thenReturn(true);
        when(p1State.getBench()).thenReturn(List.of(exPokemon));
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_BASIC_POKEMON, null, "p1", null);

        mainPhase.handleAction(state, action);

        verify(missionEventPublisher, atLeastOnce()).publishEvent(any());
    }

    @Test
    void handleAction_PlayBasicPokemon_FullBench_PublishesFillBenchMission() {
        ActiveState state = createState(2);
        PokemonCard basic = createPokemon("p1", "Pikachu", PokemonStage.BASIC);
        when(p1State.findInHandById("p1")).thenReturn(Optional.of(basic));
        when(p1State.addToBench(basic)).thenReturn(true);
        // Bench size of 5 triggers FILL_BENCH mission
        when(p1State.getBench()).thenReturn(List.of(
                createPokemon("b1", "A", PokemonStage.BASIC),
                createPokemon("b2", "B", PokemonStage.BASIC),
                createPokemon("b3", "C", PokemonStage.BASIC),
                createPokemon("b4", "D", PokemonStage.BASIC),
                basic
        ));
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_BASIC_POKEMON, null, "p1", null);

        mainPhase.handleAction(state, action);

        verify(missionEventPublisher, atLeastOnce()).publishEvent(any());
    }

    // ── onEnter — non-ActiveState ──────────────────────────────────────────────

    @Test
    void onEnter_NonActiveState_DoesNotThrow() {
        ar.edu.utn.frc.tup.piii.engine.state.WaitingState waitingState =
                new ar.edu.utn.frc.tup.piii.engine.state.WaitingState();
        // Should not throw; just logs
        mainPhase.onEnter(waitingState);
    }

    @Test
    void handleAction_PlayBasicPokemon_CardNotPokemon_ShouldReturnFailure() {
        ActiveState state = createState(2);
        TrainerCard trainer = createTrainer("t1", "Potion");
        when(p1State.findInHandById("t1")).thenReturn(Optional.of(trainer));
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_BASIC_POKEMON, null, "t1", null);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("Solo se pueden colocar Pokémon Básicos"));
    }

    @Test
    void handleAction_PlayBasicPokemon_NullType_ShouldSucceed() {
        ActiveState state = createState(2);
        PokemonCard pokemonNullType = new PokemonCard("pNull", "Pikachu", null, List.of(), false,
                60, List.of(), null, null, PokemonStage.BASIC);
        when(p1State.findInHandById("pNull")).thenReturn(Optional.of(pokemonNullType));
        when(p1State.addToBench(pokemonNullType)).thenReturn(true);
        when(p1State.getBench()).thenReturn(List.of(pokemonNullType));
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_BASIC_POKEMON, null, "pNull", null);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        verify(missionEventPublisher, never()).publishEvent(argThat(event -> 
            event instanceof ar.edu.utn.frc.tup.piii.events.MissionActionEvent mae &&
            mae.getParam() != null && mae.getParam().equals("LIGHTNING")
        ));
    }

    @Test
    void handleAction_PlayBasicPokemon_GrassType_ShouldSucceedAndPublishSpecialistOnly() {
        ActiveState state = createState(2);
        PokemonCard grass = new PokemonCard("pGrass", "Bulbasaur", CardTypeEnum.GRASS, List.of(), false,
                60, List.of(), null, null, PokemonStage.BASIC);
        when(p1State.findInHandById("pGrass")).thenReturn(Optional.of(grass));
        when(p1State.addToBench(grass)).thenReturn(true);
        when(p1State.getBench()).thenReturn(List.of(grass));
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_BASIC_POKEMON, null, "pGrass", null);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        // Verify we published PLAY_TYPE_SPECIALIST (which uses grass's type name)
        verify(missionEventPublisher, atLeastOnce()).publishEvent(argThat(event ->
            event instanceof ar.edu.utn.frc.tup.piii.events.MissionActionEvent mae &&
            mae.getActionType() == MissionActionTypeEnum.PLAY_TYPE_SPECIALIST
        ));
    }

    @Test
    void handleAction_EvolvePokemon_CardNotPokemon_ShouldReturnFailure() {
        ActiveState state = createState(2);
        TrainerCard trainer = createTrainer("t1", "Potion");
        when(p1State.findInHandById("t1")).thenReturn(Optional.of(trainer));
        PlayerAction action = new PlayerAction(ActionTypeEnum.EVOLVE_POKEMON, null, "t1", "base1");

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("Fase 1 o 2"));
    }

    @Test
    void handleAction_EvolvePokemon_Stage2ToStage1_ShouldReturnFailure() {
        ActiveState state = createState(2);
        PokemonCard stage1 = createPokemon("ev1", "Raichu", PokemonStage.STAGE_1);
        PokemonCard stage2 = createPokemon("base1", "Venusaur", PokemonStage.STAGE_2);
        when(p1State.findInHandById("ev1")).thenReturn(Optional.of(stage1));
        when(p1State.findInPlayById("base1")).thenReturn(Optional.of(stage2));
        PlayerAction action = new PlayerAction(ActionTypeEnum.EVOLVE_POKEMON, null, "ev1", "base1");

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("no evoluciona directamente"));
    }

    @Test
    void handleAction_EvolvePokemon_NullEvolvesFrom_ShouldSucceed() {
        ActiveState state = createState(2);
        PokemonCard stage1 = createPokemon("ev1", "Raichu", PokemonStage.STAGE_1);
        stage1.setEvolvesFrom(null); // Null check branch
        PokemonCard base = createPokemon("base1", "Pikachu", PokemonStage.BASIC);
        when(p1State.findInHandById("ev1")).thenReturn(Optional.of(stage1));
        when(p1State.findInPlayById("base1")).thenReturn(Optional.of(base));
        when(ruleValidator.validateEvolve(base, 2)).thenReturn(ValidationResult.ok());
        when(p1State.evolve(base, stage1)).thenReturn(true);
        PlayerAction action = new PlayerAction(ActionTypeEnum.EVOLVE_POKEMON, null, "ev1", "base1");

        PhaseResult result = mainPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
    }

    @Test
    void handleAction_EvolvePokemon_Stage2Evo_ShouldPublishPhase2Mission() {
        ActiveState state = createState(2);
        PokemonCard stage2 = createPokemon("ev2", "Venusaur", PokemonStage.STAGE_2);
        PokemonCard stage1 = createPokemon("base1", "Ivysaur", PokemonStage.STAGE_1);
        when(p1State.findInHandById("ev2")).thenReturn(Optional.of(stage2));
        when(p1State.findInPlayById("base1")).thenReturn(Optional.of(stage1));
        when(ruleValidator.validateEvolve(stage1, 2)).thenReturn(ValidationResult.ok());
        when(p1State.evolve(stage1, stage2)).thenReturn(true);
        PlayerAction action = new PlayerAction(ActionTypeEnum.EVOLVE_POKEMON, null, "ev2", "base1");

        PhaseResult result = mainPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        verify(missionEventPublisher, atLeastOnce()).publishEvent(argThat(event ->
            event instanceof ar.edu.utn.frc.tup.piii.events.MissionActionEvent mae &&
            mae.getActionType() == MissionActionTypeEnum.EVOLVE_PHASE2_IN_GAME
        ));
    }

    @Test
    void handleAction_AttachEnergy_CardNotEnergy_ShouldFail() {
        ActiveState state = createState(2);
        when(ruleValidator.validateAttachEnergy(false)).thenReturn(ValidationResult.ok());
        TrainerCard trainer = createTrainer("t1", "Potion");
        when(p1State.findInHandById("t1")).thenReturn(Optional.of(trainer));
        PlayerAction action = new PlayerAction(ActionTypeEnum.ATTACH_ENERGY, null, "t1", null);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("no es una Energía"));
    }

    @Test
    void handleAction_AttachEnergy_TargetIdNotExists_FallsBackToActive() {
        ActiveState state = createState(2);
        when(ruleValidator.validateAttachEnergy(false)).thenReturn(ValidationResult.ok());
        EnergyCard energy = createEnergy("e1");
        PokemonCard active = createPokemon("p1", "Pikachu", PokemonStage.BASIC);
        when(p1State.findInHandById("e1")).thenReturn(Optional.of(energy));
        when(p1State.findInPlayById("target-nonexistent")).thenReturn(Optional.empty());
        when(p1State.getActivePokemon()).thenReturn(active);
        PlayerAction action = new PlayerAction(ActionTypeEnum.ATTACH_ENERGY, null, "e1", "target-nonexistent");

        PhaseResult result = mainPhase.handleAction(state, action);

        assertTrue(result.isSuccess());
        verify(p1State).removeFromHand(energy);
    }

    @Test
    void handleAction_PlaySupporterTrainer_PlayTrainerFails_ShouldNotSetFlag() {
        ActiveState state = createState(2);
        when(ruleValidator.validateSupporter(false)).thenReturn(ValidationResult.ok());
        // Mocking hand to return a PokemonCard instead of Trainer card, causing handlePlayTrainer to fail
        PokemonCard pokemon = createPokemon("p1", "Pikachu", PokemonStage.BASIC);
        when(p1State.findInHandById("p1")).thenReturn(Optional.of(pokemon));
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_SUPPORTER_TRAINER, null, "p1", null);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertFalse(state.isSupporterPlayedThisTurn());
    }

    @Test
    void handleAction_PlayTrainer_CustomEffectFails_ShouldReturnFailure() {
        ActiveState state = createState(2);
        TrainerCard trainer = createTrainer("t1", "Potion");
        when(p1State.findInHandById("t1")).thenReturn(Optional.of(trainer));
        
        ar.edu.utn.frc.tup.piii.engine.strategy.trainer.TrainerCardEffect mockEffect = mock(ar.edu.utn.frc.tup.piii.engine.strategy.trainer.TrainerCardEffect.class);
        when(mockEffect.apply(any())).thenReturn(EffectResult.failure("Effect failed"));
        when(trainerEffectRegistry.find("Potion")).thenReturn(Optional.of(mockEffect));
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_ITEM_TRAINER, null, "t1", null);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertEquals("Effect failed", result.getMessage());
    }

    @Test
    void handleAction_PlayStadium_CustomEffectFails_ShouldReturnFailure() {
        ActiveState state = createState(2);
        TrainerCard stadium = new TrainerCard("s1", "Chaos Tower", List.of(), false,
                TrainerTypeEnum.STADIUM, "Effect here", false);
        when(p1State.findInHandById("s1")).thenReturn(Optional.of(stadium));

        ar.edu.utn.frc.tup.piii.engine.strategy.trainer.TrainerCardEffect mockEffect = mock(ar.edu.utn.frc.tup.piii.engine.strategy.trainer.TrainerCardEffect.class);
        when(mockEffect.apply(any())).thenReturn(EffectResult.failure("Stadium effect failed"));
        when(trainerEffectRegistry.find("Chaos Tower")).thenReturn(Optional.of(mockEffect));
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_STADIUM_TRAINER, null, "s1", null);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertEquals("Stadium effect failed", result.getMessage());
    }

    @Test
    void handleAction_PlayTool_CardNotTrainer_ShouldFail() {
        ActiveState state = createState(2);
        PokemonCard pokemon = createPokemon("p1", "Pikachu", PokemonStage.BASIC);
        when(p1State.findInHandById("p1")).thenReturn(Optional.of(pokemon));
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_TOOL_TRAINER, null, "p1", null);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("no es una Herramienta"));
    }

    @Test
    void handleAction_PlayTool_CustomEffectFails_ShouldStillEquip() {
        ActiveState state = createState(2);
        TrainerCard tool = new TrainerCard("tool1", "Rocky Helmet", List.of(), false,
                TrainerTypeEnum.TOOL, "Reflect damage", false);
        PokemonCard target = createPokemon("p1", "Pikachu", PokemonStage.BASIC);
        when(p1State.findInHandById("tool1")).thenReturn(Optional.of(tool));
        when(p1State.getActivePokemon()).thenReturn(target);
        when(ruleValidator.validateTool(target)).thenReturn(ValidationResult.ok());
        
        ar.edu.utn.frc.tup.piii.engine.strategy.trainer.TrainerCardEffect mockEffect = mock(ar.edu.utn.frc.tup.piii.engine.strategy.trainer.TrainerCardEffect.class);
        when(mockEffect.apply(any())).thenReturn(EffectResult.failure("Tool effect failed"));
        when(trainerEffectRegistry.find("Rocky Helmet")).thenReturn(Optional.of(mockEffect));
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_TOOL_TRAINER, null, "tool1", null);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertTrue(result.isSuccess()); // Tool equipping always returns success
        verify(p1State).removeFromHand(tool);
    }

    @Test
    void handleAction_RetreatPokemon_NonFairyGardenStadium_DoesNotModifyRetreatCost() {
        ActiveState state = createState(2);
        TrainerCard oldStadium = new TrainerCard("s0", "Old Stadium", List.of(), false,
                TrainerTypeEnum.STADIUM, "Old effect", false);
        state.setStadiumCard(oldStadium);

        PokemonCard active = createPokemon("p1", "Pikachu", PokemonStage.BASIC);
        active.setRetreatCost(2);
        PokemonCard bench = createPokemon("p2", "Raichu", PokemonStage.BASIC);
        when(ruleValidator.validateRetreatAction(false)).thenReturn(ValidationResult.ok());
        when(p1State.getActivePokemon()).thenReturn(active);
        when(ruleValidator.validateRetreat(active)).thenReturn(ValidationResult.ok());
        when(p1State.getBench()).thenReturn(List.of(bench));
        
        // Active has no energy. Retreat cost is 2, so it should fail due to insufficient energy.
        PlayerAction action = new PlayerAction(ActionTypeEnum.RETREAT_POKEMON);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("insuficiente"));
    }

    @Test
    void handleAction_RetreatPokemon_FairyGardenStadium_NoFairyEnergy_DoesNotModifyRetreatCost() {
        ActiveState state = createState(2);
        TrainerCard fairyGarden = new TrainerCard("fg", "Fairy Garden", List.of(), false,
                TrainerTypeEnum.STADIUM, "Fairy Garden effect", false);
        state.setStadiumCard(fairyGarden);

        PokemonCard active = createPokemon("p1", "Pikachu", PokemonStage.BASIC);
        active.setRetreatCost(2);
        EnergyCard lightningEnergy = createEnergy("e1");
        active.attachEnergy(lightningEnergy); // Only 1 energy, cost is 2, and no FAIRY energy. Should fail.
        
        PokemonCard bench = createPokemon("p2", "Raichu", PokemonStage.BASIC);
        when(ruleValidator.validateRetreatAction(false)).thenReturn(ValidationResult.ok());
        when(p1State.getActivePokemon()).thenReturn(active);
        when(ruleValidator.validateRetreat(active)).thenReturn(ValidationResult.ok());
        when(p1State.getBench()).thenReturn(List.of(bench));

        PlayerAction action = new PlayerAction(ActionTypeEnum.RETREAT_POKEMON);

        PhaseResult result = mainPhase.handleAction(state, action);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("insuficiente"));
    }

    @Test
    void handleAction_NonActiveState_ShouldThrowIllegalStateException() {
        ar.edu.utn.frc.tup.piii.engine.state.WaitingState state = new ar.edu.utn.frc.tup.piii.engine.state.WaitingState();
        PlayerAction action = new PlayerAction(ActionTypeEnum.PLAY_BASIC_POKEMON, null, "p1", null);

        assertThrows(IllegalStateException.class, () -> mainPhase.handleAction(state, action));
    }

    @Test
    void handleAction_FallbackFailureBranch() {
        MainPhase customMainPhase = new MainPhase(ruleValidator, eventStore, missionEventPublisher, trainerEffectRegistry) {
            @Override
            public Set<ActionTypeEnum> getValidActions(GameState state) {
                return Set.of(ActionTypeEnum.DRAW_CARD);
            }
        };
        ActiveState state = createState(2);
        PlayerAction action = new PlayerAction(ActionTypeEnum.DRAW_CARD);
        PhaseResult result = customMainPhase.handleAction(state, action);
        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("Acción no válida en Main phase"));
    }
}
