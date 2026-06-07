package ar.edu.utn.frc.tup.piii.engine.chain;

import ar.edu.utn.frc.tup.piii.enums.StepResultEnum;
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
    public final AttackContext execute(AttackContext context) {
        if (context == null) {
            throw new AttackStepException("AttackContext must not be null in step: " + getStepName());
        }
        if (context.getStepResult() != StepResultEnum.CONTINUE) {
            log.info("Step '{}' skipped — context result is {}", getStepName(), context.getStepResult());
            return context;
        }

        log.info("Executing step '{}'", getStepName());
        try {
            if (!shouldExecute(context)) {
                log.info("Step '{}' terminated by shouldExecute", getStepName());
                return context.withStepResult(StepResultEnum.TERMINATE);
            }

            AttackContext result = doExecute(context);
            log.info("Step '{}' finished with result {}", getStepName(), result.getStepResult());

            if (result.getStepResult() == StepResultEnum.CONTINUE && next != null) {
                return next.execute(result);
            }
            return result;
        } catch (AttackStepException e) {
            log.error("AttackStepException in step '{}': {}", getStepName(), e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error in step '{}': {}", getStepName(), e.getMessage());
            throw new AttackStepException("Unexpected error in step '" + getStepName() + "'", e);
        }
    }

    protected abstract AttackContext doExecute(AttackContext context);
}
