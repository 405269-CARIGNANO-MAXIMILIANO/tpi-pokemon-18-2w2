package ar.edu.utn.frc.tup.piii.engine.chain;

public interface AttackStep {

    boolean shouldExecute(AttackContext context);

    AttackContext execute(AttackContext context);

    void setNext(AttackStep next);

    AttackStep getNext();

    String getStepName();
}
