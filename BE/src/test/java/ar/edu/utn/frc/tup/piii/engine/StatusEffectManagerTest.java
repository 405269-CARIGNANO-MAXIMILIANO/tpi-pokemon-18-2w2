package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.coin.CoinResult;
import ar.edu.utn.frc.tup.piii.engine.model.StatusEffect;
import ar.edu.utn.frc.tup.piii.engine.model.StatusEffectResult;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyInt;

class StatusEffectManagerTest {

    private CoinTossService coinToss;
    private ExclusiveStatusHandler exclusiveHandler;
    private StackableStatusHandler stackableHandler;
    private StatusEffectManager manager;

    @BeforeEach
    void setUp() {
        coinToss = mock(CoinTossService.class);
        exclusiveHandler = new ExclusiveStatusHandler();
        stackableHandler = new StackableStatusHandler();
        manager = new StatusEffectManager(coinToss, exclusiveHandler, stackableHandler);
    }

    // ── PTCG-48: Exclusivity ──────────────────────────────────────

    @Test
    void asleepReplacedByConfused() {
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffect.ASLEEP);
        manager.addStatusEffect(p, StatusEffect.CONFUSED);

        assertEquals(StatusEffect.CONFUSED, p.getPrimaryStatus());
    }

    @Test
    void confusedReplacedByParalyzed() {
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffect.CONFUSED);
        manager.addStatusEffect(p, StatusEffect.PARALYZED);

        assertEquals(StatusEffect.PARALYZED, p.getPrimaryStatus());
        assertFalse(manager.getStatusEffects(p).contains(StatusEffect.CONFUSED));
    }

    @Test
    void applyingSameStatusTwice_noChange() {
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffect.ASLEEP);
        boolean result = manager.addStatusEffect(p, StatusEffect.ASLEEP);

        assertFalse(result);
        assertEquals(StatusEffect.ASLEEP, p.getPrimaryStatus());
    }

    // ── PTCG-49: Stacking ────────────────────────────────────────

    @Test
    void burnedAndPoisoned_bothActive() {
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffect.BURNED);
        manager.addStatusEffect(p, StatusEffect.POISONED);

        Set<StatusEffect> effects = manager.getStatusEffects(p);
        assertTrue(effects.contains(StatusEffect.BURNED));
        assertTrue(effects.contains(StatusEffect.POISONED));
    }

    @Test
    void poisonedThenAsleep_bothActive() {
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffect.POISONED);
        manager.addStatusEffect(p, StatusEffect.ASLEEP);

        assertEquals(StatusEffect.ASLEEP, p.getPrimaryStatus());
        assertTrue(manager.getStatusEffects(p).contains(StatusEffect.POISONED));
    }

    @Test
    void removingBurned_doesNotAffectPoisoned() {
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffect.BURNED);
        manager.addStatusEffect(p, StatusEffect.POISONED);
        manager.removeStatusEffect(p, StatusEffect.BURNED);

        assertFalse(manager.getStatusEffects(p).contains(StatusEffect.BURNED));
        assertTrue(manager.getStatusEffects(p).contains(StatusEffect.POISONED));
    }

    // ── PTCG-47: Between-turns processing ────────────────────────

    @Test
    void poisoned_adds1CounterPerTurn() {
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffect.POISONED);
        manager.processStatusEffects(p);

        verify(p).addDamageCounters(1);
    }

    @Test
    void burned_tailsAdds2Counters() {
        when(coinToss.tossCoin()).thenReturn(CoinResult.TAILS);
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffect.BURNED);
        manager.processStatusEffects(p);

        verify(p).addDamageCounters(2);
    }

    @Test
    void burned_headsNoDamage() {
        when(coinToss.tossCoin()).thenReturn(CoinResult.HEADS);
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffect.BURNED);
        manager.processStatusEffects(p);

        verify(p, never()).addDamageCounters(anyInt());
    }

    @Test
    void asleep_headsWakesUp() {
        when(coinToss.tossCoin()).thenReturn(CoinResult.HEADS);
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffect.ASLEEP);
        manager.processStatusEffects(p);

        assertEquals(StatusEffect.NONE, p.getPrimaryStatus());
    }

    @Test
    void asleep_tailsStaysAsleep() {
        when(coinToss.tossCoin()).thenReturn(CoinResult.TAILS);
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffect.ASLEEP);
        manager.processStatusEffects(p);

        assertEquals(StatusEffect.ASLEEP, p.getPrimaryStatus());
    }

    @Test
    void paralyzed_autoCures() {
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffect.PARALYZED);
        manager.processStatusEffects(p);

        assertEquals(StatusEffect.NONE, p.getPrimaryStatus());
    }

    @Test
    void poisonedAndBurned_totalDamage3CountersPerTurn() {
        when(coinToss.tossCoin()).thenReturn(CoinResult.TAILS);
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffect.POISONED);
        manager.addStatusEffect(p, StatusEffect.BURNED);

        List<StatusEffectResult> results = manager.processStatusEffects(p);

        int totalDamage = results.stream()
                .mapToInt(StatusEffectResult::getDamageCountersAdded).sum();
        assertEquals(3, totalDamage); // 1 (poison) + 2 (burn)
    }

    @Test
    void clearAllStatuses_removesEverything() {
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffect.ASLEEP);
        manager.addStatusEffect(p, StatusEffect.BURNED);
        manager.addStatusEffect(p, StatusEffect.POISONED);
        manager.clearAllStatuses(p);

        assertEquals(StatusEffect.NONE, p.getPrimaryStatus());
        assertTrue(manager.getStatusEffects(p).isEmpty());
    }

    @Test
    void canAttack_falseWhenAsleep() {
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffect.ASLEEP);
        assertFalse(manager.canAttack(p));
    }

    @Test
    void canAttack_falseWhenParalyzed() {
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffect.PARALYZED);
        assertFalse(manager.canAttack(p));
    }

    @Test
    void canAttack_trueWhenConfused() {
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffect.CONFUSED);
        assertTrue(manager.canAttack(p));
    }

    @Test
    void canRetreat_falseWhenParalyzed() {
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffect.PARALYZED);
        assertFalse(manager.canRetreat(p));
    }

    // ── helpers ──────────────────────────────────────────────────

    private PokemonCard mockPokemon() {
        PokemonCard real = new PokemonCard(
                "id", "TestMon", CardType.COLORLESS, List.of(), false,
                100, List.of(), null, null, PokemonStage.BASIC);
        return spy(real);
    }
}
