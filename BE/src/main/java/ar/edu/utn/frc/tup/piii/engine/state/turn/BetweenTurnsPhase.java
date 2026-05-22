package ar.edu.utn.frc.tup.piii.engine.state.turn;

/**
 * Processing between turns:
 * 1. Poisoned — place 1 damage counter
 * 2. Burned — coin flip: tails = 2 damage counters
 * 3. Asleep — coin flip: heads = wake up
 * 4. Paralyzed — auto-cure
 * 5. Check Pokemon Ability effects
 * 6. Check if any Pokemon is knocked out
 *
 * Transitions to DrawPhase of the next player's turn.
 */
public class BetweenTurnsPhase implements TurnPhase {

    // TODO: implement
}
