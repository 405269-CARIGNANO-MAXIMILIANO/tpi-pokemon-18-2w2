package ar.edu.utn.frc.tup.piii.engine.chain;

import lombok.Getter;
import lombok.Setter;

/**
 * Carries the shared state of an attack resolution across all pipeline steps.
 * Stub — fields for attacker, defender, attack, and game state will be added
 * once the domain model is available.
 */
@Getter
@Setter
public class AttackContext {

    //TODO: add attacker, defender, selected attack, and game state fields

    private StepResult stepResult = StepResult.CONTINUE;
}
