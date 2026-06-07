package ar.edu.utn.frc.tup.piii.engine.chain;

public class InsufficientEnergyException extends AttackPipelineException {

    public InsufficientEnergyException(String message, AttackContext context) {
        super(message, context);
    }
}
