package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.CoinResultEnum;
import ar.edu.utn.frc.tup.piii.enums.StatusEffectEnum;
import ar.edu.utn.frc.tup.piii.services.CoinTossService;
import ar.edu.utn.frc.tup.piii.services.StatusEffectManagerService;
import ar.edu.utn.frc.tup.piii.services.impl.StatusEffectManagerServiceImpl;
import ar.edu.utn.frc.tup.piii.engine.model.StatusEffectResult;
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

class StatusEffectManagerServiceTest {

    private CoinTossService coinToss;
    private ExclusiveStatusHandler exclusiveHandler;
    private StackableStatusHandler stackableHandler;
    private StatusEffectManagerService manager;

    @BeforeEach
    void setUp() {
        coinToss = mock(CoinTossService.class);
        exclusiveHandler = new ExclusiveStatusHandler();
        stackableHandler = new StackableStatusHandler();
        manager = new StatusEffectManagerServiceImpl(coinToss, exclusiveHandler, stackableHandler);
    }

    // ── PTCG-48: Exclusivity ──────────────────────────────────────

    @Test
    void asleepReplacedByConfused() {
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffectEnum.ASLEEP);
        manager.addStatusEffect(p, StatusEffectEnum.CONFUSED);

        assertEquals(StatusEffectEnum.CONFUSED, p.getPrimaryStatus());
    }

    @Test
    void confusedReplacedByParalyzed() {
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffectEnum.CONFUSED);
        manager.addStatusEffect(p, StatusEffectEnum.PARALYZED);

        assertEquals(StatusEffectEnum.PARALYZED, p.getPrimaryStatus());
        assertFalse(manager.getStatusEffects(p).contains(StatusEffectEnum.CONFUSED));
    }

    @Test
    void applyingSameStatusTwice_noChange() {
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffectEnum.ASLEEP);
        boolean result = manager.addStatusEffect(p, StatusEffectEnum.ASLEEP);

        assertFalse(result);
        assertEquals(StatusEffectEnum.ASLEEP, p.getPrimaryStatus());
    }

    // ── PTCG-49: Stacking ────────────────────────────────────────

    @Test
    void burnedAndPoisoned_bothActive() {
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffectEnum.BURNED);
        manager.addStatusEffect(p, StatusEffectEnum.POISONED);

        Set<StatusEffectEnum> effects = manager.getStatusEffects(p);
        assertTrue(effects.contains(StatusEffectEnum.BURNED));
        assertTrue(effects.contains(StatusEffectEnum.POISONED));
    }

    @Test
    void poisonedThenAsleep_bothActive() {
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffectEnum.POISONED);
        manager.addStatusEffect(p, StatusEffectEnum.ASLEEP);

        assertEquals(StatusEffectEnum.ASLEEP, p.getPrimaryStatus());
        assertTrue(manager.getStatusEffects(p).contains(StatusEffectEnum.POISONED));
    }

    @Test
    void removingBurned_doesNotAffectPoisoned() {
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffectEnum.BURNED);
        manager.addStatusEffect(p, StatusEffectEnum.POISONED);
        manager.removeStatusEffect(p, StatusEffectEnum.BURNED);

        assertFalse(manager.getStatusEffects(p).contains(StatusEffectEnum.BURNED));
        assertTrue(manager.getStatusEffects(p).contains(StatusEffectEnum.POISONED));
    }

    // ── PTCG-47: Between-turns processing ────────────────────────

    @Test
    void poisoned_adds1CounterPerTurn() {
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffectEnum.POISONED);
        manager.processStatusEffects(p);

        verify(p).addDamageCounters(1);
    }

    @Test
    void burned_tailsAdds2Counters() {
        when(coinToss.tossCoin()).thenReturn(CoinResultEnum.TAILS);
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffectEnum.BURNED);
        manager.processStatusEffects(p);

        verify(p).addDamageCounters(2);
    }

    @Test
    void burned_headsNoDamage() {
        when(coinToss.tossCoin()).thenReturn(CoinResultEnum.HEADS);
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffectEnum.BURNED);
        manager.processStatusEffects(p);

        verify(p, never()).addDamageCounters(anyInt());
    }

    @Test
    void asleep_headsWakesUp() {
        when(coinToss.tossCoin()).thenReturn(CoinResultEnum.HEADS);
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffectEnum.ASLEEP);
        manager.processStatusEffects(p);

        assertEquals(StatusEffectEnum.NONE, p.getPrimaryStatus());
    }

    @Test
    void asleep_tailsStaysAsleep() {
        when(coinToss.tossCoin()).thenReturn(CoinResultEnum.TAILS);
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffectEnum.ASLEEP);
        manager.processStatusEffects(p);

        assertEquals(StatusEffectEnum.ASLEEP, p.getPrimaryStatus());
    }

    @Test
    void paralyzed_autoCures() {
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffectEnum.PARALYZED);
        manager.processStatusEffects(p);

        assertEquals(StatusEffectEnum.NONE, p.getPrimaryStatus());
    }

    @Test
    void poisonedAndBurned_totalDamage3CountersPerTurn() {
        when(coinToss.tossCoin()).thenReturn(CoinResultEnum.TAILS);
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffectEnum.POISONED);
        manager.addStatusEffect(p, StatusEffectEnum.BURNED);

        List<StatusEffectResult> results = manager.processStatusEffects(p);

        int totalDamage = results.stream()
                .mapToInt(StatusEffectResult::getDamageCountersAdded).sum();
        assertEquals(3, totalDamage);
    }

    @Test
    void clearAllStatuses_removesEverything() {
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffectEnum.ASLEEP);
        manager.addStatusEffect(p, StatusEffectEnum.BURNED);
        manager.addStatusEffect(p, StatusEffectEnum.POISONED);
        manager.clearAllStatuses(p);

        assertEquals(StatusEffectEnum.NONE, p.getPrimaryStatus());
        assertTrue(manager.getStatusEffects(p).isEmpty());
    }

    @Test
    void canAttack_falseWhenAsleep() {
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffectEnum.ASLEEP);
        assertFalse(manager.canAttack(p));
    }

    @Test
    void canAttack_falseWhenParalyzed() {
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffectEnum.PARALYZED);
        assertFalse(manager.canAttack(p));
    }

    @Test
    void canAttack_trueWhenConfused() {
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffectEnum.CONFUSED);
        assertTrue(manager.canAttack(p));
    }

    @Test
    void canRetreat_falseWhenParalyzed() {
        PokemonCard p = mockPokemon();
        manager.addStatusEffect(p, StatusEffectEnum.PARALYZED);
        assertFalse(manager.canRetreat(p));
    }

    // ── helpers ──────────────────────────────────────────────────

    private PokemonCard mockPokemon() {
        PokemonCard real = new PokemonCard(
                "id", "TestMon", CardTypeEnum.COLORLESS, List.of(), false,
                100, List.of(), null, null, PokemonStage.BASIC);
        return spy(real);
    }
}
