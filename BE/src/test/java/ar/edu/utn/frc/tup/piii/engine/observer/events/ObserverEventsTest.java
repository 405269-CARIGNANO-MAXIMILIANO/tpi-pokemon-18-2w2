package ar.edu.utn.frc.tup.piii.engine.observer.events;

import ar.edu.utn.frc.tup.piii.enums.StatusEffectEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.VictoryReasonEnum;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ObserverEventsTest {

    private final UUID gameId = UUID.randomUUID();
    private final UUID playerId = UUID.randomUUID();

    // ── AttackEvent ──────────────────────────────────────────────────────────

    @Test
    void attackEvent_record_storesAllFields() {
        UUID attackerId = UUID.randomUUID();
        UUID defenderId = UUID.randomUUID();
        AttackEvent event = new AttackEvent(gameId, attackerId, defenderId, "Thunder Bolt", 90);
        assertThat(event.gameId()).isEqualTo(gameId);
        assertThat(event.attackerId()).isEqualTo(attackerId);
        assertThat(event.defenderId()).isEqualTo(defenderId);
        assertThat(event.attackName()).isEqualTo("Thunder Bolt");
        assertThat(event.damage()).isEqualTo(90);
    }

    @Test
    void attackEvent_equalRecords_areEqual() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        AttackEvent e1 = new AttackEvent(gameId, a, b, "Hit", 10);
        AttackEvent e2 = new AttackEvent(gameId, a, b, "Hit", 10);
        assertThat(e1).isEqualTo(e2);
        assertThat(e1.hashCode()).isEqualTo(e2.hashCode());
    }

    @Test
    void attackEvent_differentDamage_notEqual() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        assertThat(new AttackEvent(gameId, a, b, "Hit", 10))
                .isNotEqualTo(new AttackEvent(gameId, a, b, "Hit", 20));
    }

    // ── DrawCardEvent ─────────────────────────────────────────────────────────

    @Test
    void drawCardEvent_record_storesAllFields() {
        DrawCardEvent event = new DrawCardEvent(gameId, playerId, "xy1-1");
        assertThat(event.gameId()).isEqualTo(gameId);
        assertThat(event.playerId()).isEqualTo(playerId);
        assertThat(event.cardId()).isEqualTo("xy1-1");
    }

    @Test
    void drawCardEvent_equalRecords_areEqual() {
        DrawCardEvent e1 = new DrawCardEvent(gameId, playerId, "xy1-1");
        DrawCardEvent e2 = new DrawCardEvent(gameId, playerId, "xy1-1");
        assertThat(e1).isEqualTo(e2);
    }

    @Test
    void drawCardEvent_differentCardId_notEqual() {
        assertThat(new DrawCardEvent(gameId, playerId, "xy1-1"))
                .isNotEqualTo(new DrawCardEvent(gameId, playerId, "xy1-2"));
    }

    // ── GameEndEvent ──────────────────────────────────────────────────────────

    @Test
    void gameEndEvent_record_storesAllFields() {
        UUID winnerId = UUID.randomUUID();
        UUID loserId = UUID.randomUUID();
        GameEndEvent event = new GameEndEvent(gameId, winnerId, loserId, VictoryReasonEnum.PRIZE_CARDS);
        assertThat(event.gameId()).isEqualTo(gameId);
        assertThat(event.winnerId()).isEqualTo(winnerId);
        assertThat(event.loserId()).isEqualTo(loserId);
        assertThat(event.reason()).isEqualTo(VictoryReasonEnum.PRIZE_CARDS);
    }

    @Test
    void gameEndEvent_differentReason_notEqual() {
        UUID w = UUID.randomUUID();
        UUID l = UUID.randomUUID();
        assertThat(new GameEndEvent(gameId, w, l, VictoryReasonEnum.PRIZE_CARDS))
                .isNotEqualTo(new GameEndEvent(gameId, w, l, VictoryReasonEnum.NO_POKEMON));
    }

    // ── PlayCardEvent ─────────────────────────────────────────────────────────

    @Test
    void playCardEvent_record_storesAllFields() {
        PlayCardEvent event = new PlayCardEvent(gameId, playerId, "xy1-1", "Pikachu");
        assertThat(event.gameId()).isEqualTo(gameId);
        assertThat(event.playerId()).isEqualTo(playerId);
        assertThat(event.cardId()).isEqualTo("xy1-1");
        assertThat(event.cardName()).isEqualTo("Pikachu");
    }

    @Test
    void playCardEvent_equalRecords_areEqual() {
        PlayCardEvent e1 = new PlayCardEvent(gameId, playerId, "xy1-1", "Pikachu");
        PlayCardEvent e2 = new PlayCardEvent(gameId, playerId, "xy1-1", "Pikachu");
        assertThat(e1).isEqualTo(e2);
        assertThat(e1.hashCode()).isEqualTo(e2.hashCode());
    }

    @Test
    void playCardEvent_differentName_notEqual() {
        assertThat(new PlayCardEvent(gameId, playerId, "xy1-1", "Pikachu"))
                .isNotEqualTo(new PlayCardEvent(gameId, playerId, "xy1-1", "Raichu"));
    }

    // ── StatusEffectEvent ─────────────────────────────────────────────────────

    @Test
    void statusEffectEvent_record_applied() {
        UUID pokemonId = UUID.randomUUID();
        StatusEffectEvent event = new StatusEffectEvent(gameId, pokemonId, StatusEffectEnum.PARALYZED, true);
        assertThat(event.gameId()).isEqualTo(gameId);
        assertThat(event.pokemonId()).isEqualTo(pokemonId);
        assertThat(event.effect()).isEqualTo(StatusEffectEnum.PARALYZED);
        assertThat(event.applied()).isTrue();
    }

    @Test
    void statusEffectEvent_record_notApplied() {
        UUID pokemonId = UUID.randomUUID();
        StatusEffectEvent event = new StatusEffectEvent(gameId, pokemonId, StatusEffectEnum.BURNED, false);
        assertThat(event.applied()).isFalse();
    }

    @Test
    void statusEffectEvent_equalRecords_areEqual() {
        UUID pokemonId = UUID.randomUUID();
        StatusEffectEvent e1 = new StatusEffectEvent(gameId, pokemonId, StatusEffectEnum.POISONED, true);
        StatusEffectEvent e2 = new StatusEffectEvent(gameId, pokemonId, StatusEffectEnum.POISONED, true);
        assertThat(e1).isEqualTo(e2);
    }

    @Test
    void statusEffectEvent_differentEffect_notEqual() {
        UUID pokemonId = UUID.randomUUID();
        assertThat(new StatusEffectEvent(gameId, pokemonId, StatusEffectEnum.BURNED, true))
                .isNotEqualTo(new StatusEffectEvent(gameId, pokemonId, StatusEffectEnum.ASLEEP, true));
    }

    // ── TurnPhaseEvent ────────────────────────────────────────────────────────

    @Test
    void turnPhaseEvent_record_storesAllFields() {
        TurnPhaseEvent event = new TurnPhaseEvent(gameId, playerId, TurnPhaseTypeEnum.DRAW);
        assertThat(event.gameId()).isEqualTo(gameId);
        assertThat(event.playerId()).isEqualTo(playerId);
        assertThat(event.phase()).isEqualTo(TurnPhaseTypeEnum.DRAW);
    }

    @Test
    void turnPhaseEvent_equalRecords_areEqual() {
        TurnPhaseEvent e1 = new TurnPhaseEvent(gameId, playerId, TurnPhaseTypeEnum.MAIN);
        TurnPhaseEvent e2 = new TurnPhaseEvent(gameId, playerId, TurnPhaseTypeEnum.MAIN);
        assertThat(e1).isEqualTo(e2);
        assertThat(e1.hashCode()).isEqualTo(e2.hashCode());
    }

    @Test
    void turnPhaseEvent_differentPhase_notEqual() {
        assertThat(new TurnPhaseEvent(gameId, playerId, TurnPhaseTypeEnum.DRAW))
                .isNotEqualTo(new TurnPhaseEvent(gameId, playerId, TurnPhaseTypeEnum.ATTACK));
    }

    // ── Empty stub classes (no fields to test, just verify instantiation) ─────

    @Test
    void specialConditionAppliedEvent_canBeInstantiated() {
        SpecialConditionAppliedEvent event = new SpecialConditionAppliedEvent();
        assertThat(event).isNotNull();
    }

    @Test
    void turnEndedEvent_canBeInstantiated() {
        TurnEndedEvent event = new TurnEndedEvent();
        assertThat(event).isNotNull();
    }

    @Test
    void gameFinishedEvent_canBeInstantiated() {
        GameFinishedEvent event = new GameFinishedEvent();
        assertThat(event).isNotNull();
    }
}
