package ar.edu.utn.frc.tup.piii.engine.chain;

public class AttackCancelledByConfusionException extends AttackPipelineException {

    public AttackCancelledByConfusionException(AttackContext ctx) {
        super(ctx.getAttacker().getName() + " está Confundido y el ataque falló.", ctx);
    }
}
