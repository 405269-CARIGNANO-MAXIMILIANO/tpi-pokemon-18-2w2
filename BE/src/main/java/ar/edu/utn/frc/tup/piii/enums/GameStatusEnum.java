package ar.edu.utn.frc.tup.piii.enums;

/**
 * Persistence-level representation of a game's lifecycle status.
 *
 * Maps to the engine State pattern:
 *   WAITING  → WaitingState
 *   SETUP    → SetupState
 *   ACTIVE   → ActiveState
 *   FINISHED → FinishedState
 */
public enum GameStatusEnum {
    WAITING,
    SETUP,
    ACTIVE,
    FINISHED,
    ABANDONED
}
