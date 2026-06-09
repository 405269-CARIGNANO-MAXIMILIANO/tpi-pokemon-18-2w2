package ar.edu.utn.frc.tup.piii.engine.chain.handlers;

import ar.edu.utn.frc.tup.piii.services.CoinTossService;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackCancelledByConfusionException;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.CoinResultEnum;
import ar.edu.utn.frc.tup.piii.enums.DamageTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.StatusEffectEnum;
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
        PokemonCard attacker = pokemon(StatusEffectEnum.NONE);
        AttackContext ctx = context(attacker);

        AttackContext result = handler.handle(ctx);

        assertThat(result).isSameAs(ctx);
        verify(coinTossService, never()).tossCoin();
    }

    @Test
    void confused_heads_attackProceeds() {
        PokemonCard attacker = pokemon(StatusEffectEnum.CONFUSED);
        AttackContext ctx = context(attacker);

        when(coinTossService.tossCoin()).thenReturn(CoinResultEnum.HEADS);

        AttackContext result = handler.handle(ctx);

        assertThat(result.getCoinFlips()).containsEntry("confusion", CoinResultEnum.HEADS);
        assertThat(attacker.getDamageCounters()).isZero();
    }

    @Test
    void confused_tails_attackCancelled_attacker3Counters() {
        PokemonCard attacker = pokemon(StatusEffectEnum.CONFUSED);
        AttackContext ctx = context(attacker);

        when(coinTossService.tossCoin()).thenReturn(CoinResultEnum.TAILS);

        assertThatThrownBy(() -> handler.handle(ctx))
            .isInstanceOf(AttackCancelledByConfusionException.class)
            .satisfies(ex -> {
                AttackContext failCtx = ((AttackCancelledByConfusionException) ex).getContext();
                assertThat(failCtx.getCoinFlips()).containsEntry("confusion", CoinResultEnum.TAILS);
            });

        assertThat(attacker.getDamageCounters()).isEqualTo(3);
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private PokemonCard pokemon(StatusEffectEnum status) {
        PokemonCard p = new PokemonCard(
            "p-1", "Psyduck", CardTypeEnum.WATER, List.of(), false,
            60, List.of(), null, null, PokemonStage.BASIC);
        p.setPrimaryStatus(status);
        return p;
    }

    private AttackContext context(PokemonCard attacker) {
        Map<EnergyTypeEnum, Integer> cost = new EnumMap<>(EnergyTypeEnum.class);
        cost.put(EnergyTypeEnum.WATER, 1);
        Attack attack = new Attack("Scratch", 10, cost, null, List.of(), DamageTypeEnum.NORMAL);
        return AttackContext.builder()
            .attacker(attacker)
            .attack(attack)
            .build();
    }
}
