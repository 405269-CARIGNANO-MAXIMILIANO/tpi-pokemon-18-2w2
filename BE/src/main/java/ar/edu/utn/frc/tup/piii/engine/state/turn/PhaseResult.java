package ar.edu.utn.frc.tup.piii.engine.state.turn;

import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;

public class PhaseResult {

    private final boolean success;
    private final TurnPhaseTypeEnum nextPhase;
    private final String message;

    private PhaseResult(boolean success, TurnPhaseTypeEnum nextPhase, String message) {
        this.success = success;
        this.nextPhase = nextPhase;
        this.message = message;
    }

    public static PhaseResult success() {
        return new PhaseResult(true, null, null);
    }

    public static PhaseResult success(String message) {
        return new PhaseResult(true, null, message);
    }

    public static PhaseResult successWithTransition(TurnPhaseTypeEnum nextPhase) {
        if (nextPhase == null) {
            throw new IllegalArgumentException("nextPhase cannot be null for a transition result");
        }
        return new PhaseResult(true, nextPhase, null);
    }

    public static PhaseResult failure(String message) {
        return new PhaseResult(false, null, message);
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
}
