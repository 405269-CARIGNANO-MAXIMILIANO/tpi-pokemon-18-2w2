package ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect;

import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.EffectResult;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.ItemEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.TrainerEffectContext;

import java.util.List;
import java.util.Random;

/** Roller Skates — flip a coin. If heads, draw 3 cards. */
public class RollerSkatesEffect implements ItemEffectStrategy {

    private final Random random;

    public RollerSkatesEffect() {
        this.random = new Random();
    }

    RollerSkatesEffect(Random random) {
        this.random = random;
    }

    @Override
    public EffectResult apply(TrainerEffectContext ctx) {
        boolean heads = random.nextBoolean();
        if (!heads) {
            return EffectResult.ok("Roller Skates: salió cruz. No robás cartas.");
        }
        List<?> drawn = ctx.actingPlayer().drawCards(3);
        return EffectResult.ok("Roller Skates: salió cara. Robaste " + drawn.size() + " cartas.");
    }
}
