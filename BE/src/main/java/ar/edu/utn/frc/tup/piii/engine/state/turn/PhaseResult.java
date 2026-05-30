package ar.edu.utn.frc.tup.piii.engine.state.turn;

public class PhaseResult {

    private final boolean success;
    private final TurnPhaseType nextPhase;
    private final String message;

    private PhaseResult(boolean success, TurnPhaseType nextPhase, String message) {
        this.success = success;
        this.nextPhase = nextPhase;
        this.message = message;
    }

    public static PhaseResult success() {
        return new PhaseResult(true, null, null);
    }

    public static PhaseResult successWithTransition(TurnPhaseType nextPhase) {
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

    public TurnPhaseType getNextPhase() {
        return nextPhase;
    }

    public boolean hasTransition() {
        return nextPhase != null;
    }

    public String getMessage() {
        return message;
    }
}
