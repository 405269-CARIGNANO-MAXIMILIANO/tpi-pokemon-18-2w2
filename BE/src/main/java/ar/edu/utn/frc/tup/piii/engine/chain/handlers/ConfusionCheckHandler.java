package ar.edu.utn.frc.tup.piii.engine.chain.handlers;

import ar.edu.utn.frc.tup.piii.services.CoinTossService;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackCancelledByConfusionException;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackHandler;
import ar.edu.utn.frc.tup.piii.enums.CoinResultEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Step 2 — If the Active Pokemon is Confused, flip a coin.
 * Tails: attack fails, attacker takes 3 damage counters, chain stops.
 * Heads: continue chain.
 */
@Component
@RequiredArgsConstructor
public class ConfusionCheckHandler extends AttackHandler {

    private final CoinTossService coinTossService;

    @Override
    public AttackContext handle(AttackContext ctx) {
        if (!ctx.attackerIsConfused()) {
            return next != null ? next.handle(ctx) : ctx;
        }

        CoinResultEnum flip = coinTossService.tossCoin();
        AttackContext withFlip = ctx.withCoinFlip("confusion", flip);

        if (flip == CoinResultEnum.TAILS) {
            ctx.getAttacker().addDamageCounters(3);
            throw new AttackCancelledByConfusionException(withFlip);
        }

        return next != null ? next.handle(withFlip) : withFlip;
    }
}
