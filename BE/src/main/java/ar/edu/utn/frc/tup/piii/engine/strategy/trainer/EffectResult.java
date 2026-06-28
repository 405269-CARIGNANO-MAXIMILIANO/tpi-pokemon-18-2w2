package ar.edu.utn.frc.tup.piii.engine.strategy.trainer;

public record EffectResult(boolean success, String message) {

    public static EffectResult ok() {
        return new EffectResult(true, "");
    }

    public static EffectResult ok(String message) {
        return new EffectResult(true, message);
    }

    public static EffectResult failure(String message) {
        return new EffectResult(false, message);
    }

    public boolean isFailure() {
        return !success;
    }
}
