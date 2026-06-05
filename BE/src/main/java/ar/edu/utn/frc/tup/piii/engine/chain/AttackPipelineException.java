package ar.edu.utn.frc.tup.piii.engine.chain;

public class AttackPipelineException extends RuntimeException {

    private final AttackContext context;

    public AttackPipelineException(String message, AttackContext context) {
        super(message);
        this.context = context;
    }

    public AttackContext getContext() {
        return context;
    }
}
