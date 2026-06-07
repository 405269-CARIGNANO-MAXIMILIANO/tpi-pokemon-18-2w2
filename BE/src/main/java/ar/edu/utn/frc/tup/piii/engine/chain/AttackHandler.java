package ar.edu.utn.frc.tup.piii.engine.chain;

/**
 * Abstract base class for the Chain of Responsibility attack pipeline.
 *
 * Each concrete handler implements one step of the 7-step attack resolution (RF-01c).
 * Handlers are chained — each one calls next.handle(context) to continue,
 * or stops the chain when the attack is blocked or fails.
 *
 * See handlers/ for the 7 concrete implementations.
 */
public abstract class AttackHandler {

    protected AttackHandler next;

    public AttackHandler setNext(AttackHandler next) {
        this.next = next;
        return next;
    }

    public abstract AttackContext handle(AttackContext context);
}
