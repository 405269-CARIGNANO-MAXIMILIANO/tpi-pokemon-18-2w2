package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.engine.state.GameState;

import java.util.Set;

/**
 * State pattern — represents a phase within an active turn.
 *
 * Implementations: SetupPhase, DrawPhase, MainPhase, AttackPhase, BetweenTurnsPhase.
 * Base class: BaseTurnPhase.
 */
public interface TurnPhase {

    void onEnter(GameState state);

    void onExit(GameState state);

    PhaseResult handleAction(GameState state, PlayerAction action);

    Set<ActionType> getValidActions(GameState state);

    boolean canTransitionTo(TurnPhase nextPhase);

    TurnPhaseType getPhaseType();
}
