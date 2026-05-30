package ar.edu.utn.frc.tup.piii.engine.chain;

public class AttackStepException extends RuntimeException {

    public AttackStepException(String message) {
        super(message);
    }

    public AttackStepException(String message, Throwable cause) {
        super(message, cause);
    }
}
