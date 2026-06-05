package ar.edu.utn.frc.tup.piii.engine.chain.handlers;

import ar.edu.utn.frc.tup.piii.engine.chain.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackHandler;

/**
 * Step 7 — Applies post-damage effects via the attack's AttackEffectStrategy.
 * Examples: apply special conditions, discard Energy, damage Bench Pokemon, heal attacker.
 */
public class PostDamageHandler extends AttackHandler {

    // TODO: implement — delegate to AttackEffectStrategy (PTCG-45)
    @Override
    public AttackContext handle(AttackContext context) {
        return next != null ? next.handle(context) : context;
    }
}
