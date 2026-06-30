package ar.edu.utn.frc.tup.piii.engine.model;

import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;

import java.util.Collections;
import java.util.List;

/**
 * Result returned by TurnManager.handleAction() and GameEngineService.executeAction().
 */
public class ActionResult {

    private final boolean success;
    private final String message;
    private final TurnPhaseTypeEnum nextPhase;
    private final List<String> extraLogs;

    private ActionResult(boolean success, String message, TurnPhaseTypeEnum nextPhase, List<String> extraLogs) {
        this.success = success;
        this.message = message;
        this.nextPhase = nextPhase;
        this.extraLogs = extraLogs != null ? extraLogs : Collections.emptyList();
    }

    public static ActionResult success() {
        return new ActionResult(true, null, null, null);
    }

    public static ActionResult success(String message) {
        return new ActionResult(true, message, null, null);
    }

    public static ActionResult successWithTransition(TurnPhaseTypeEnum nextPhase) {
        return new ActionResult(true, null, nextPhase, null);
    }

    public static ActionResult successWithTransition(TurnPhaseTypeEnum nextPhase, String message) {
        return new ActionResult(true, message, nextPhase, null);
    }

    public static ActionResult successWithTransition(TurnPhaseTypeEnum nextPhase, String message, List<String> extraLogs) {
        return new ActionResult(true, message, nextPhase, extraLogs);
    }

    public static ActionResult failure(String message) {
        return new ActionResult(false, message, null, null);
    }

    public boolean isSuccess() { return success; }

    public String getMessage() { return message; }

    public TurnPhaseTypeEnum getNextPhase() { return nextPhase; }

    public boolean hasTransition() { return nextPhase != null; }

    public List<String> getExtraLogs() { return extraLogs; }
}
