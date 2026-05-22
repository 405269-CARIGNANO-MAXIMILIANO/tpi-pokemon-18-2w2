package ar.edu.utn.frc.tup.piii.engine.strategy.attack;

/**
 * Strategy for attack effects beyond base damage.
 *
 * Examples: damage to Bench Pokemon, apply special condition, heal attacker,
 * discard Energy, flip coins for extra damage.
 *
 * Each concrete implementation handles one specific attack's additional effect.
 * Base damage calculation is always handled by DamageCalculator — this strategy
 * handles only the post-damage effects (step 7 of RF-01c).
 */
public interface AttackEffectStrategy {

    // TODO: define execute(attackContext) method
}
