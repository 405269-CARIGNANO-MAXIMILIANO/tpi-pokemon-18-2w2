package ar.edu.utn.frc.tup.piii;

import ar.edu.utn.frc.tup.piii.engine.RuleValidator;
import ar.edu.utn.frc.tup.piii.services.StatusEffectManagerService;
import ar.edu.utn.frc.tup.piii.engine.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.engine.model.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.VictoryResult;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.entities.GameEventEntity;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.DamageTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EventTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.StatusEffectEnum;
import ar.edu.utn.frc.tup.piii.enums.VictoryReasonEnum;
import ar.edu.utn.frc.tup.piii.services.EventStoreService;
import ar.edu.utn.frc.tup.piii.services.StateSnapshotService;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Uses an in-memory H2 database (Flyway disabled) with schema created by Hibernate.
 */
@SpringBootTest
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:gametest;DB_CLOSE_ON_EXIT=FALSE;MODE=PostgreSQL",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "game.snapshot.frequency=5"
})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class GameEngineIntegrationTest {

    @Autowired
    private EventStoreService eventStore;

    @Autowired
    private StateSnapshotService stateSnapshotService;

    @Autowired
    private RuleValidator ruleValidator;

    @Autowired
    private VictoryConditionChecker victoryConditionChecker;

    @Autowired
    private StatusEffectManagerService statusEffectManager;

    private UUID gameId;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        gameId   = UUID.randomUUID();
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
    }

    // ── EventStore ────────────────────────────────────────────────────────────

    @Test
    @Transactional
    void eventStore_appendEvent_incrementsSequenceNumber() {
        GameEventEntity e1 = eventStore.appendEvent(gameId, EventTypeEnum.CARD_DRAWN, Map.of("card", "001"));
        GameEventEntity e2 = eventStore.appendEvent(gameId, EventTypeEnum.CARD_DRAWN, Map.of("card", "002"));

        assertThat(e1.getSequenceNumber()).isEqualTo(1);
        assertThat(e2.getSequenceNumber()).isEqualTo(2);
    }

    @Test
    @Transactional
    void eventStore_getEventsSince_returnsOnlySubsequentEvents() {
        eventStore.appendEvent(gameId, EventTypeEnum.CARD_DRAWN, Map.of());
        eventStore.appendEvent(gameId, EventTypeEnum.CARD_DRAWN, Map.of());
        eventStore.appendEvent(gameId, EventTypeEnum.ATTACK_RESOLVED, Map.of());

        List<GameEventEntity> since2 = eventStore.getEventsSince(gameId, 2);

        assertThat(since2).hasSize(2);
        assertThat(since2.get(0).getSequenceNumber()).isEqualTo(2);
        assertThat(since2.get(1).getSequenceNumber()).isEqualTo(3);
    }

    @Test
    @Transactional
    void eventStore_getLastSequenceNumber_returnsZeroWhenNoEvents() {
        assertThat(eventStore.getLastSequenceNumber(gameId)).isEqualTo(0);
    }

    @Test
    @Transactional
    void eventStore_getLastSequenceNumber_reflectsLastAppendedEvent() {
        eventStore.appendEvent(gameId, EventTypeEnum.CARD_DRAWN, Map.of());
        eventStore.appendEvent(gameId, EventTypeEnum.CARD_DRAWN, Map.of());
        eventStore.appendEvent(gameId, EventTypeEnum.CARD_DRAWN, Map.of());

        assertThat(eventStore.getLastSequenceNumber(gameId)).isEqualTo(3);
    }

    @Test
    @Transactional
    void eventStore_differentGames_haveIndependentSequences() {
        UUID game2 = UUID.randomUUID();

        eventStore.appendEvent(gameId, EventTypeEnum.CARD_DRAWN, Map.of());
        eventStore.appendEvent(gameId, EventTypeEnum.CARD_DRAWN, Map.of());
        GameEventEntity g2Event = eventStore.appendEvent(game2, EventTypeEnum.CARD_DRAWN, Map.of());

        assertThat(g2Event.getSequenceNumber()).isEqualTo(1);
        assertThat(eventStore.getLastSequenceNumber(gameId)).isEqualTo(2);
    }

    // ── StateSnapshotService ──────────────────────────────────────────────────

    @Test
    @Transactional
    void stateSnapshot_saveAndRetrieve_roundTrip() {
        ObjectNode state = JsonNodeFactory.instance.objectNode();
        state.put("turn", 1);
        state.put("activePlayer", player1Id.toString());

        stateSnapshotService.saveSnapshot(gameId, state, 1);
        var latest = stateSnapshotService.getLatestSnapshot(gameId);

        assertThat(latest).isPresent();
        assertThat(latest.get().getGameId()).isEqualTo(gameId);
        assertThat(latest.get().getSequenceNumber()).isEqualTo(1);
        assertThat(latest.get().getGameState().get("turn").asInt()).isEqualTo(1);
    }

    @Test
    @Transactional
    void stateSnapshot_getLatestSnapshot_returnsHighestSequence() {
        ObjectNode state = JsonNodeFactory.instance.objectNode();

        stateSnapshotService.saveSnapshot(gameId, state, 1);
        stateSnapshotService.saveSnapshot(gameId, state, 3);
        stateSnapshotService.saveSnapshot(gameId, state, 2);

        var latest = stateSnapshotService.getLatestSnapshot(gameId);

        assertThat(latest).isPresent();
        assertThat(latest.get().getSequenceNumber()).isEqualTo(3);
    }

    @Test
    @Transactional
    void stateSnapshot_onPhaseTransition_alwaysCreatesSnapshot() {
        ObjectNode state = JsonNodeFactory.instance.objectNode();
        state.put("phase", "ATTACK");

        stateSnapshotService.onPhaseTransition(gameId, state, "ATTACK");

        var latest = stateSnapshotService.getLatestSnapshot(gameId);
        assertThat(latest).isPresent();
        assertThat(latest.get().getGameId()).isEqualTo(gameId);
    }

    @Test
    @Transactional
    void stateSnapshot_onActionCompleted_createsSnapshotAtFrequency() {
        ObjectNode state = JsonNodeFactory.instance.objectNode();

        // Append exactly 5 events (frequency configured to 5 in test properties)
        for (int i = 0; i < 5; i++) {
            eventStore.appendEvent(gameId, EventTypeEnum.CARD_DRAWN, Map.of());
        }

        // Sequence number 5 should trigger a snapshot (5 % 5 == 0)
        stateSnapshotService.onActionCompleted(gameId, state);

        var latest = stateSnapshotService.getLatestSnapshot(gameId);
        assertThat(latest).isPresent();
    }

    @Test
    @Transactional
    void stateSnapshot_onActionCompleted_doesNotCreateSnapshotBetweenFrequency() {
        ObjectNode state = JsonNodeFactory.instance.objectNode();

        // Append 3 events (frequency is 5, so no snapshot yet)
        for (int i = 0; i < 3; i++) {
            eventStore.appendEvent(gameId, EventTypeEnum.CARD_DRAWN, Map.of());
        }

        stateSnapshotService.onActionCompleted(gameId, state);

        var latest = stateSnapshotService.getLatestSnapshot(gameId);
        assertThat(latest).isEmpty();
    }

    @Test
    @Transactional
    void stateSnapshot_getSnapshotsSince_returnsOnlyLater() {
        ObjectNode state = JsonNodeFactory.instance.objectNode();
        stateSnapshotService.saveSnapshot(gameId, state, 1);
        stateSnapshotService.saveSnapshot(gameId, state, 5);
        stateSnapshotService.saveSnapshot(gameId, state, 10);

        var since5 = stateSnapshotService.getSnapshotsSince(gameId, 5);

        assertThat(since5).hasSize(1);
        assertThat(since5.get(0).getSequenceNumber()).isEqualTo(10);
    }

    // ── RuleValidator ─────────────────────────────────────────────────────────

    @Test
    void ruleValidator_canAttack_withSufficientEnergyAndNoStatus() {
        PokemonCard attacker = charmanderWithEnergy();
        Attack attack = ember();

        ValidationResult result = ruleValidator.validateAttack(attacker, attack);

        assertThat(result.isValid()).isTrue();
    }

    @Test
    void ruleValidator_cannotAttack_whenParalyzed() {
        PokemonCard attacker = charmanderWithEnergy();
        attacker.setPrimaryStatus(StatusEffectEnum.PARALYZED);
        Attack attack = ember();

        ValidationResult result = ruleValidator.validateAttack(attacker, attack);

        assertThat(result.isValid()).isFalse();
        assertThat(result.getErrorMessage()).containsIgnoringCase("PARALYZED");
    }

    @Test
    void ruleValidator_cannotAttack_whenInsufficientEnergy() {
        PokemonCard attacker = charmanderNoEnergy();
        Attack attack = ember();

        ValidationResult result = ruleValidator.validateAttack(attacker, attack);

        assertThat(result.isValid()).isFalse();
        assertThat(result.getErrorMessage()).containsIgnoringCase("Energía insuficiente");
    }

    @Test
    void ruleValidator_canRetreat_whenHealthy() {
        PokemonCard pokemon = charmanderNoEnergy();

        ValidationResult result = ruleValidator.validateRetreat(pokemon);

        assertThat(result.isValid()).isTrue();
    }

    @Test
    void ruleValidator_cannotRetreat_whenAsleep() {
        PokemonCard pokemon = charmanderNoEnergy();
        pokemon.setPrimaryStatus(StatusEffectEnum.ASLEEP);

        ValidationResult result = ruleValidator.validateRetreat(pokemon);

        assertThat(result.isValid()).isFalse();
    }

    @Test
    void ruleValidator_cannotEvolve_onSameTurnAsEntry() {
        PokemonCard pokemon = charmanderNoEnergy();
        pokemon.setEntryTurn(3);

        ValidationResult result = ruleValidator.validateEvolve(pokemon, 3);

        assertThat(result.isValid()).isFalse();
    }

    @Test
    void ruleValidator_canEvolve_onLaterTurn() {
        PokemonCard pokemon = charmanderNoEnergy();
        pokemon.setEntryTurn(2);

        ValidationResult result = ruleValidator.validateEvolve(pokemon, 4);

        assertThat(result.isValid()).isTrue();
    }

    @Test
    void ruleValidator_cannotAttachSecondEnergy() {
        ValidationResult result = ruleValidator.validateAttachEnergy(true);

        assertThat(result.isValid()).isFalse();
    }

    @Test
    void ruleValidator_canAttachFirstEnergy() {
        ValidationResult result = ruleValidator.validateAttachEnergy(false);

        assertThat(result.isValid()).isTrue();
    }

    // ── VictoryConditionChecker ───────────────────────────────────────────────

    @Test
    @Transactional
    void victoryChecker_player1WinsByPoints() {
        Optional<VictoryResult> result = checkVictory(3, 0, false, false, false);

        assertThat(result).isPresent();
        assertThat(result.get().getWinnerId()).isEqualTo(player1Id);
        assertThat(result.get().getReason()).isEqualTo(VictoryReasonEnum.POINTS);
    }

    @Test
    @Transactional
    void victoryChecker_player2WinsByPoints() {
        Optional<VictoryResult> result = checkVictory(0, 3, false, false, false);

        assertThat(result).isPresent();
        assertThat(result.get().getWinnerId()).isEqualTo(player2Id);
        assertThat(result.get().getReason()).isEqualTo(VictoryReasonEnum.POINTS);
    }

    @Test
    @Transactional
    void victoryChecker_player1WinsByNoPokemon_opponent() {
        Optional<VictoryResult> result = checkVictory(0, 0, false, true, false);

        assertThat(result).isPresent();
        assertThat(result.get().getWinnerId()).isEqualTo(player1Id);
        assertThat(result.get().getReason()).isEqualTo(VictoryReasonEnum.NO_POKEMON);
    }

    @Test
    @Transactional
    void victoryChecker_player2WinsByEmptyDeck() {
        Optional<VictoryResult> result = checkVictory(0, 0, false, false, true);

        assertThat(result).isPresent();
        assertThat(result.get().getWinnerId()).isEqualTo(player2Id);
        assertThat(result.get().getReason()).isEqualTo(VictoryReasonEnum.EMPTY_DECK);
    }

    @Test
    @Transactional
    void victoryChecker_noVictory_whenConditionsNotMet() {
        Optional<VictoryResult> result = checkVictory(1, 2, false, false, false);

        assertThat(result).isEmpty();
    }

    @Test
    @Transactional
    void victoryChecker_appendsEventOnVictory() {
        checkVictory(3, 0, false, false, false);

        List<GameEventEntity> events = eventStore.getEventsSince(gameId, 1);
        assertThat(events).isNotEmpty();
        assertThat(events.get(0).getEventType()).isEqualTo(EventTypeEnum.VICTORY_DECLARED);
    }

    @Test
    void victoryChecker_calculatePoints_normalPokemon_returnsOne() {
        PokemonCard pokemon = charmanderNoEnergy();

        assertThat(victoryConditionChecker.calculatePoints(pokemon)).isEqualTo(1);
    }

    @Test
    void victoryChecker_calculatePoints_exPokemon_returnsTwo() {
        PokemonCard ex = new PokemonCard(
            UUID.randomUUID().toString(), "Charizard EX", CardTypeEnum.FIRE, List.of(),
            true, 180, List.of(), null, null, PokemonStage.BASIC, true, false);

        assertThat(victoryConditionChecker.calculatePoints(ex)).isEqualTo(2);
    }

    // ── StatusEffectManager ───────────────────────────────────────────────────

    @Test
    void statusEffectManager_addParalyzed_blocksAttack() {
        PokemonCard pokemon = charmanderNoEnergy();

        statusEffectManager.addStatusEffect(pokemon, StatusEffectEnum.PARALYZED);

        assertThat(statusEffectManager.canAttack(pokemon)).isFalse();
        assertThat(statusEffectManager.canRetreat(pokemon)).isFalse();
    }

    @Test
    void statusEffectManager_addAsleep_blocksAttack() {
        PokemonCard pokemon = charmanderNoEnergy();

        statusEffectManager.addStatusEffect(pokemon, StatusEffectEnum.ASLEEP);

        assertThat(statusEffectManager.canAttack(pokemon)).isFalse();
    }

    @Test
    void statusEffectManager_addConfused_doesNotBlockAttack() {
        PokemonCard pokemon = charmanderNoEnergy();

        statusEffectManager.addStatusEffect(pokemon, StatusEffectEnum.CONFUSED);

        assertThat(statusEffectManager.canAttack(pokemon)).isTrue();
    }

    @Test
    void statusEffectManager_removeStatus_clearsEffect() {
        PokemonCard pokemon = charmanderNoEnergy();
        statusEffectManager.addStatusEffect(pokemon, StatusEffectEnum.PARALYZED);

        boolean removed = statusEffectManager.removeStatusEffect(pokemon, StatusEffectEnum.PARALYZED);

        assertThat(removed).isTrue();
        assertThat(statusEffectManager.canAttack(pokemon)).isTrue();
    }

    @Test
    void statusEffectManager_processParalyzed_autoCuresAfterTurn() {
        PokemonCard pokemon = charmanderNoEnergy();
        statusEffectManager.addStatusEffect(pokemon, StatusEffectEnum.PARALYZED);

        statusEffectManager.processStatusEffects(pokemon);

        assertThat(pokemon.getPrimaryStatus()).isEqualTo(StatusEffectEnum.NONE);
    }

    @Test
    void statusEffectManager_processPoisoned_addsDamageCounters() {
        PokemonCard pokemon = charmanderNoEnergy();
        statusEffectManager.addStatusEffect(pokemon, StatusEffectEnum.POISONED);

        statusEffectManager.processStatusEffects(pokemon);

        assertThat(pokemon.getDamageCounters()).isGreaterThan(0);
    }

    @Test
    void statusEffectManager_clearAllStatuses_removesEverything() {
        PokemonCard pokemon = charmanderNoEnergy();
        statusEffectManager.addStatusEffect(pokemon, StatusEffectEnum.POISONED);
        statusEffectManager.addStatusEffect(pokemon, StatusEffectEnum.BURNED);

        statusEffectManager.clearAllStatuses(pokemon);

        assertThat(statusEffectManager.getStatusEffects(pokemon)).isEmpty();
    }

    @Test
    void statusEffectManager_getStatusEffects_returnsAll() {
        PokemonCard pokemon = charmanderNoEnergy();
        statusEffectManager.addStatusEffect(pokemon, StatusEffectEnum.POISONED);
        statusEffectManager.addStatusEffect(pokemon, StatusEffectEnum.BURNED);

        var effects = statusEffectManager.getStatusEffects(pokemon);

        assertThat(effects).contains(StatusEffectEnum.POISONED, StatusEffectEnum.BURNED);
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private PokemonCard charmanderWithEnergy() {
        PokemonCard p = new PokemonCard(
            UUID.randomUUID().toString(), "Charmander", CardTypeEnum.FIRE, List.of(), false,
            60, List.of(), null, null, PokemonStage.BASIC);
        EnergyCard fire = new EnergyCard(
            UUID.randomUUID().toString(), "Fire Energy", List.of(), false,
            EnergyTypeEnum.FIRE, List.of(EnergyTypeEnum.FIRE), true);
        p.attachEnergy(fire);
        return p;
    }

    private PokemonCard charmanderNoEnergy() {
        return new PokemonCard(
            UUID.randomUUID().toString(), "Charmander", CardTypeEnum.FIRE, List.of(), false,
            60, List.of(), null, null, PokemonStage.BASIC);
    }

    private Attack ember() {
        Map<EnergyTypeEnum, Integer> cost = new EnumMap<>(EnergyTypeEnum.class);
        cost.put(EnergyTypeEnum.FIRE, 1);
        return new Attack("Ember", 30, cost, null, List.of(), DamageTypeEnum.NORMAL);
    }

    private Optional<VictoryResult> checkVictory(
            int p1Points, int p2Points,
            boolean p1NoBench, boolean p2NoBench,
            boolean currentDeckEmpty) {
        return victoryConditionChecker.check(
            p1Points, p2Points,
            p1NoBench, p2NoBench,
            currentDeckEmpty,
            List.of(charmanderNoEnergy()), List.of(charmanderNoEnergy()),
            gameId, player1Id, player2Id);
    }
}
