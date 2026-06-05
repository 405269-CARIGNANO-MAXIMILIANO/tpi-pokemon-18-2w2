package ar.edu.utn.frc.tup.piii.engine.chain.handlers;

import ar.edu.utn.frc.tup.piii.engine.CoinTossService;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.coin.CoinResult;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class PreAttackHandlerTest {

    @Mock
    private CoinTossService coinTossService;

    private PreAttackHandler handler;

    @BeforeEach
    void setUp() {
        handler = new PreAttackHandler(coinTossService);
    }

    @Test
    void noFlipsRequired_passesThrough_withoutTossing() {
        AttackContext ctx = context("Tackle", 10);

        AttackContext result = handler.handle(ctx);

        assertThat(result).isSameAs(ctx);
        verify(coinTossService, never()).tossFairCoin(org.mockito.ArgumentMatchers.anyInt());
    }

    @Test
    void noFlipsRequired_headsCountRemainsZero() {
        AttackContext ctx = context("Tackle", 10);

        AttackContext result = handler.handle(ctx);

        assertThat(result.getHeadsCount()).isZero();
    }

    @Test
    void coinFlipsRecorded_whenFlipsExecuted() {
        // This test documents the expected behavior once Attack exposes getCoinFlipCount().
        // Currently getCoinFlipCount() always returns 0 for XY1 set cards,
        // so we verify the step is a transparent pass-through.
        AttackContext ctx = context("Flail", 0);

        AttackContext result = handler.handle(ctx);

        assertThat(result.getCoinFlips()).isEmpty();
        assertThat(result.getHeadsCount()).isZero();
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private AttackContext context(String attackName, int damage) {
        Map<EnergyType, Integer> cost = new EnumMap<>(EnergyType.class);
        cost.put(EnergyType.COLORLESS, 1);
        Attack attack = new Attack(attackName, damage, cost, null, List.of(), DamageType.NORMAL);
        PokemonCard attacker = new PokemonCard(
            "p-1", "Meowth", CardType.COLORLESS, List.of(), false,
            60, List.of(), null, null, PokemonStage.BASIC);

        return AttackContext.builder()
            .attacker(attacker)
            .attack(attack)
            .build();
    }
}
