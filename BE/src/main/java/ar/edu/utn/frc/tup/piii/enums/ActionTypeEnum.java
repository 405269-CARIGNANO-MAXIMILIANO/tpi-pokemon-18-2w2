package ar.edu.utn.frc.tup.piii.enums;

/**
 * All player-initiated actions across every turn phase.
 */
public enum ActionTypeEnum {

    
    // Setup phase
    CHOOSE_ACTIVE_POKEMON,
    CHOOSE_BENCH_POKEMON,

    // Draw phase
    DRAW_CARD,

    // Main phase
    PLAY_BASIC_POKEMON,
    EVOLVE_POKEMON,
    ATTACH_ENERGY,
    PLAY_ITEM_TRAINER,
    PLAY_SUPPORTER_TRAINER,
    PLAY_STADIUM_TRAINER,
    PLAY_TOOL_TRAINER,
    USE_ABILITY,
    RETREAT_POKEMON,
    END_TURN,

    // Attack phase
    USE_ATTACK,
    SKIP_ATTACK
}
