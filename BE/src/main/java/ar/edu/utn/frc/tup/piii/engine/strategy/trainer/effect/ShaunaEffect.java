package ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect;

import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.EffectResult;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.SupporterEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.TrainerEffectContext;

import java.util.List;

/** Shauna — draw 5 cards. */
public class ShaunaEffect implements SupporterEffectStrategy {

    @Override
    public EffectResult apply(TrainerEffectContext ctx) {
        var ps = ctx.actingPlayer();
        ps.returnHandToDeck();
        ps.shuffle();
        List<?> drawn = ps.drawCards(5);
        return EffectResult.ok("Shauna: shuffled hand into deck and drew " + drawn.size() + " cards.");
    }
}
