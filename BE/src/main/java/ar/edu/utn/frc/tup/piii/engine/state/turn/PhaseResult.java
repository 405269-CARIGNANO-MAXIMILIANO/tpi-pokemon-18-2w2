package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;

import java.util.Collections;
import java.util.List;

public class PhaseResult {

    private final boolean success;
    private final TurnPhaseTypeEnum nextPhase;
    private final String message;
    private final List<String> extraLogs;

    private PhaseResult(boolean success, TurnPhaseTypeEnum nextPhase, String message, List<String> extraLogs) {
        this.success = success;
        this.nextPhase = nextPhase;
        this.message = message;
        this.extraLogs = extraLogs != null ? extraLogs : Collections.emptyList();
    }

    public static PhaseResult success() {
        return new PhaseResult(true, null, null, null);
    }

    public static PhaseResult success(String message) {
        return new PhaseResult(true, null, message, null);
    }

    public static PhaseResult successWithTransition(TurnPhaseTypeEnum nextPhase) {
        if (nextPhase == null) {
            throw new IllegalArgumentException("nextPhase cannot be null for a transition result");
        }
        return new PhaseResult(true, nextPhase, null, null);
    }

    public static PhaseResult successWithTransition(TurnPhaseTypeEnum nextPhase, String message) {
        if (nextPhase == null) {
            throw new IllegalArgumentException("nextPhase cannot be null for a transition result");
        }
        return new PhaseResult(true, nextPhase, message, null);
    }

    public static PhaseResult successWithTransition(TurnPhaseTypeEnum nextPhase, String message, List<String> extraLogs) {
        if (nextPhase == null) {
            throw new IllegalArgumentException("nextPhase cannot be null for a transition result");
        }
        return new PhaseResult(true, nextPhase, message, extraLogs);
    }

    public static PhaseResult failure(String message) {
        return new PhaseResult(false, null, message, null);
    }

    public boolean isSuccess() {
        return success;
    }

    public TurnPhaseTypeEnum getNextPhase() {
        return nextPhase;
    }

    public boolean hasTransition() {
        return nextPhase != null;
    }

    public String getMessage() {
        return message;
    }

    public List<String> getExtraLogs() {
        return extraLogs;
    }
}
