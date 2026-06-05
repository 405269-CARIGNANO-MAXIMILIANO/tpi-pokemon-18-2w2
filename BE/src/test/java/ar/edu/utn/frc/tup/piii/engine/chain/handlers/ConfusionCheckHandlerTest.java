package ar.edu.utn.frc.tup.piii.engine.chain.handlers;

import ar.edu.utn.frc.tup.piii.engine.CoinTossService;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackCancelledByConfusionException;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.coin.CoinResult;
import ar.edu.utn.frc.tup.piii.engine.model.StatusEffect;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.DamageType;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyType;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConfusionCheckHandlerTest {

    @Mock
    private CoinTossService coinTossService;

    private ConfusionCheckHandler handler;

    @BeforeEach
    void setUp() {
        handler = new ConfusionCheckHandler(coinTossService);
    }

    @Test
    void notConfused_passesThrough_withoutFlipping() {
        PokemonCard attacker = pokemon(StatusEffect.NONE);
        AttackContext ctx = context(attacker);

        AttackContext result = handler.handle(ctx);

        assertThat(result).isSameAs(ctx);
        verify(coinTossService, never()).tossCoin();
    }

    @Test
    void confused_heads_attackProceeds() {
        PokemonCard attacker = pokemon(StatusEffect.CONFUSED);
        AttackContext ctx = context(attacker);

        when(coinTossService.tossCoin()).thenReturn(CoinResult.HEADS);

        AttackContext result = handler.handle(ctx);

        assertThat(result.getCoinFlips()).containsEntry("confusion", CoinResult.HEADS);
        assertThat(attacker.getDamageCounters()).isZero();
    }

    @Test
    void confused_tails_attackCancelled_attacker3Counters() {
        PokemonCard attacker = pokemon(StatusEffect.CONFUSED);
        AttackContext ctx = context(attacker);

        when(coinTossService.tossCoin()).thenReturn(CoinResult.TAILS);

        assertThatThrownBy(() -> handler.handle(ctx))
            .isInstanceOf(AttackCancelledByConfusionException.class)
            .satisfies(ex -> {
                AttackContext failCtx = ((AttackCancelledByConfusionException) ex).getContext();
                assertThat(failCtx.getCoinFlips()).containsEntry("confusion", CoinResult.TAILS);
            });

        assertThat(attacker.getDamageCounters()).isEqualTo(3);
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private PokemonCard pokemon(StatusEffect status) {
        PokemonCard p = new PokemonCard(
            "p-1", "Psyduck", CardType.WATER, List.of(), false,
            60, List.of(), null, null, PokemonStage.BASIC);
        p.setPrimaryStatus(status);
        return p;
    }

    private AttackContext context(PokemonCard attacker) {
        Map<EnergyType, Integer> cost = new EnumMap<>(EnergyType.class);
        cost.put(EnergyType.WATER, 1);
        Attack attack = new Attack("Scratch", 10, cost, null, List.of(), DamageType.NORMAL);
        return AttackContext.builder()
            .attacker(attacker)
            .attack(attack)
            .build();
    }
}
