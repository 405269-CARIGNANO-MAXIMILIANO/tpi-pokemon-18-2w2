package ar.edu.utn.frc.tup.piii.engine.chain;

import ar.edu.utn.frc.tup.piii.engine.chain.handlers.ConfusionCheckHandler;
import ar.edu.utn.frc.tup.piii.engine.chain.handlers.DamageApplicationHandler;
import ar.edu.utn.frc.tup.piii.engine.chain.handlers.EnergyValidationHandler;
import ar.edu.utn.frc.tup.piii.engine.chain.handlers.ModifierHandler;
import ar.edu.utn.frc.tup.piii.engine.chain.handlers.PostDamageStep;
import ar.edu.utn.frc.tup.piii.engine.chain.handlers.PreAttackHandler;
import ar.edu.utn.frc.tup.piii.engine.chain.handlers.SelectionHandler;
import ar.edu.utn.frc.tup.piii.engine.observer.GameEventPublisherInterface;
import ar.edu.utn.frc.tup.piii.engine.observer.events.AttackEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Orchestrates the 7-step attack resolution pipeline (RF-01c).
 *
 * Each step is executed sequentially. If a step throws an exception the pipeline
 * terminates immediately and the exception propagates to the caller.
 * Per-step wall-clock durations are logged after a successful run, and an
 * AttackEvent is published for audit observers.
 *
 * Handlers are injected individually so they can be replaced with test doubles
 * without modifying the pipeline logic.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AttackPipeline {

    // Step 1 — energy + status (PARALYZED / ASLEEP) pre-check
    private final EnergyValidationHandler validationStep;
    // Step 2 — confusion coin flip
    private final ConfusionCheckHandler confusionStep;
    // Step 3 — target resolution
    private final SelectionHandler targetingStep;
    // Step 4 — pre-attack coin flips
    private final PreAttackHandler coinFlipStep;
    // Step 5 — external damage modifiers from previous turn
    private final ModifierHandler externalEffectsStep;
    // Step 6 — damage calculation and counter placement
    private final DamageApplicationHandler damageCalculationStep;
    // Step 7 — status effects, recoil, KO processing
    private final PostDamageStep postAttackStep;

    private final GameEventPublisherInterface eventPublisher;

    /**
     * Checks that the context carries the minimum data required to enter the pipeline.
     * Defender is allowed to be null here: SelectionHandler (step 3) sets the default target.
     */
    public boolean validatePreconditions(AttackContext context) {
        if (context == null) {
            log.warn("validatePreconditions: context is null");
            return false;
        }
        if (context.getAttacker() == null) {
            log.warn("validatePreconditions: attacker is null");
            return false;
        }
        if (context.getAttack() == null) {
            log.warn("validatePreconditions: attack is null");
            return false;
        }
        if (context.getGameState() == null) {
            log.warn("validatePreconditions: gameState is null");
            return false;
        }
        return true;
    }

    /**
     * Runs the full 7-step pipeline and returns the final context.
     * Throws {@link AttackPipelineException} (or a subclass) on any pipeline failure.
     */
    public AttackContext executeAttack(AttackContext context) {
        if (!validatePreconditions(context)) {
            throw new AttackPipelineException("Pipeline preconditions not met", context);
        }

        Map<String, Long> stepDurations = new LinkedHashMap<>();
        AttackContext current = context;

        current = runStep("VALIDATION",         current, ctx -> validationStep.handle(ctx),         stepDurations);
        current = runStep("CONFUSION",          current, ctx -> confusionStep.handle(ctx),          stepDurations);
        current = runStep("TARGETING",          current, ctx -> targetingStep.handle(ctx),          stepDurations);
        current = runStep("COIN_FLIP",          current, ctx -> coinFlipStep.handle(ctx),           stepDurations);
        current = runStep("EXTERNAL_EFFECTS",   current, ctx -> externalEffectsStep.handle(ctx),    stepDurations);
        current = runStep("DAMAGE_CALCULATION", current, ctx -> damageCalculationStep.handle(ctx),  stepDurations);
        current = runStep("POST_ATTACK",        current, ctx -> postAttackStep.execute(ctx),        stepDurations);

        logStepDurations(stepDurations);
        publishAttackEvent(current);

        return current;
    }

    private AttackContext runStep(String name,
                                  AttackContext ctx,
                                  Function<AttackContext, AttackContext> fn,
                                  Map<String, Long> durations) {
        long start = System.nanoTime();
        log.info("Pipeline step '{}' — start", name);
        try {
            AttackContext result = fn.apply(ctx);
            log.info("Pipeline step '{}' — done", name);
            return result;
        } finally {
            durations.put(name, System.nanoTime() - start);
        }
    }

    private void logStepDurations(Map<String, Long> durations) {
        long totalNs = durations.values().stream().mapToLong(Long::longValue).sum();
        String summary = durations.entrySet().stream()
                .map(e -> e.getKey() + "=" + TimeUnit.NANOSECONDS.toMicros(e.getValue()) + "µs")
                .collect(Collectors.joining(", "));
        log.info("Attack pipeline complete — total {}ms | {}", TimeUnit.NANOSECONDS.toMillis(totalNs), summary);
    }

    private void publishAttackEvent(AttackContext context) {
        try {
            UUID attackerId = UUID.fromString(context.getAttacker().getId());
            UUID defenderId = context.getDefender() != null
                    ? UUID.fromString(context.getDefender().getId())
                    : null;
            int damage = context.getDamage().intValue();
            // gameId is not exposed by GameState yet; null is intentional until ActiveState is implemented
            eventPublisher.publish(new AttackEvent(null, attackerId, defenderId,
                    context.getAttack().getName(), damage));
        } catch (Exception e) {
            log.warn("AttackEvent not published: {}", e.getMessage());
        }
    }
}
