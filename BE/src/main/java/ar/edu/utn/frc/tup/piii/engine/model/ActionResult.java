package ar.edu.utn.frc.tup.piii.engine.model;

import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;

/**
 * Result returned by TurnManager.handleAction() and GameEngineService.executeAction().
 */
public class ActionResult {

    private final boolean success;
    private final String message;
    private final TurnPhaseTypeEnum nextPhase;

    private ActionResult(boolean success, String message, TurnPhaseTypeEnum nextPhase) {
        this.success = success;
        this.message = message;
        this.nextPhase = nextPhase;
    }

    public static ActionResult success() {
        return new ActionResult(true, null, null);
    }

    public static ActionResult success(String message) {
        return new ActionResult(true, message, null);
    }

    public static ActionResult successWithTransition(TurnPhaseTypeEnum nextPhase) {
        return new ActionResult(true, null, nextPhase);
    }

    public static ActionResult failure(String message) {
        return new ActionResult(false, message, null);
    }

    public boolean isSuccess() { return success; }

    public String getMessage() { return message; }

    public TurnPhaseTypeEnum getNextPhase() { return nextPhase; }

    public boolean hasTransition() { return nextPhase != null; }
}
