package ar.edu.utn.frc.tup.piii.engine.chain;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public abstract class BaseAttackStep implements AttackStep {

    private AttackStep next;

    @Override
    public void setNext(AttackStep next) {
        this.next = next;
    }

    @Override
    public AttackStep getNext() {
        return next;
    }

    /**
     * Template method: validates context, guards via shouldExecute, delegates to
     * doExecute, then advances the chain if the result is still CONTINUE.
     */
    @Override
    public final void execute(AttackContext context) {
        if (context == null) {
            throw new AttackStepException("AttackContext must not be null in step: " + getStepName());
        }
        if (context.getStepResult() != StepResult.CONTINUE) {
            log.info("Step '{}' skipped — context result is {}", getStepName(), context.getStepResult());
            return;
        }

        log.info("Executing step '{}'", getStepName());
        try {
            if (!shouldExecute(context)) {
                log.info("Step '{}' terminated by shouldExecute", getStepName());
                context.setStepResult(StepResult.TERMINATE);
                return;
            }

            doExecute(context);
            log.info("Step '{}' finished with result {}", getStepName(), context.getStepResult());

            if (context.getStepResult() == StepResult.CONTINUE && next != null) {
                next.execute(context);
            }
        } catch (AttackStepException e) {
            context.setStepResult(StepResult.ERROR);
            log.error("AttackStepException in step '{}': {}", getStepName(), e.getMessage());
            throw e;
        } catch (Exception e) {
            context.setStepResult(StepResult.ERROR);
            log.error("Unexpected error in step '{}': {}", getStepName(), e.getMessage());
            throw new AttackStepException("Unexpected error in step '" + getStepName() + "'", e);
        }
    }

    protected abstract void doExecute(AttackContext context);
}
