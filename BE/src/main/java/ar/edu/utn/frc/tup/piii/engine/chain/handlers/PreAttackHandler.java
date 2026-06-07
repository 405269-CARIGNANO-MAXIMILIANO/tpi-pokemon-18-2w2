package ar.edu.utn.frc.tup.piii.engine.chain.handlers;

import ar.edu.utn.frc.tup.piii.engine.CoinTossService;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackHandler;
import ar.edu.utn.frc.tup.piii.engine.coin.CoinResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Step 4 — Executes coin flips required by the attack before damage is calculated.
 * Records each result in the context and stores the total heads count for
 * variable-damage attacks (e.g. "30× number of heads").
 *
 * Attack.getCoinFlipCount() is not yet part of the domain model for the XY1 set.
 * When coin-dependent attacks are added, implement the flip loop below and set
 * ctx.headsCount so DamageApplicationHandler can use it.
 */
@Component
@RequiredArgsConstructor
public class PreAttackHandler extends AttackHandler {

    private final CoinTossService coinTossService;

    @Override
    public AttackContext handle(AttackContext ctx) {
        int flipCount = getCoinFlipCount(ctx);

        if (flipCount == 0) {
            return next != null ? next.handle(ctx) : ctx;
        }

        List<CoinResult> results = coinTossService.tossFairCoin(flipCount);
        AttackContext current = ctx;
        int heads = 0;

        for (int i = 0; i < results.size(); i++) {
            CoinResult result = results.get(i);
            current = current.withCoinFlip("flip_" + i, result);
            if (result == CoinResult.HEADS) heads++;
        }

        AttackContext withHeads = current.toBuilder().headsCount(heads).build();
        return next != null ? next.handle(withHeads) : withHeads;
    }

    // Placeholder until Attack model exposes coinFlipCount for XY1 set cards
    private int getCoinFlipCount(AttackContext ctx) {
        return 0;
    }
}
