package ar.edu.utn.frc.tup.piii.engine.strategy.trainer;

/**
 * Strategy interface for Trainer card effects.
 * Each concrete implementation handles one specific card's effect.
 */
public interface TrainerCardEffect {
    EffectResult apply(TrainerEffectContext ctx);
}
