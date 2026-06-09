package ar.edu.utn.frc.tup.piii.engine.chain.handlers;

import ar.edu.utn.frc.tup.piii.engine.ExclusiveStatusHandler;
import ar.edu.utn.frc.tup.piii.engine.KnockoutProcessor;
import ar.edu.utn.frc.tup.piii.engine.StackableStatusHandler;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.chain.BaseAttackStep;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.enums.DamageTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.StatusEffectEnum;
import ar.edu.utn.frc.tup.piii.enums.StepResultEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Step 7 (BaseAttackStep chain) — post-damage effects.
 * Applies status conditions from the attack, handles recoil, and initiates partial KO
 * processing (discards attached cards + removes from play). Prize-card granting is
 * delegated to the caller (GameEngineService) which has access to full player context.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PostDamageStep extends BaseAttackStep {

    private final ExclusiveStatusHandler exclusiveStatusHandler;
    private final StackableStatusHandler stackableStatusHandler;
    private final KnockoutProcessor knockoutProcessor;

    @Override
    public boolean shouldExecute(AttackContext context) {
        return true;
    }

    @Override
    public String getStepName() {
        return "POST_DAMAGE";
    }

    @Override
    protected AttackContext doExecute(AttackContext context) {
        applyStatusEffects(context);
        processRecoil(context);
        processKnockouts(context);
        clearTemporaryEffects(context);
        return context.withStepResult(StepResultEnum.TERMINATE);
    }

    private void applyStatusEffects(AttackContext context) {
        List<StatusEffectEnum> conditions = context.getAttack().getSpecialConditions();
        if (conditions.isEmpty()) return;

        PokemonCard defender = context.getDefender();
        for (StatusEffectEnum effect : conditions) {
            if (effect == StatusEffectEnum.NONE) continue;

            if (stackableStatusHandler.canStackWith(StatusEffectEnum.NONE, effect)) {
                boolean applied = stackableStatusHandler.applyStackableEffect(defender, effect);
                log.info("{} aplicado a {} (stackeable) — éxito: {}", effect, defender.getName(), applied);
            } else if (exclusiveStatusHandler.isExclusive(effect)) {
                boolean applied = exclusiveStatusHandler.applyExclusiveStatus(defender, effect);
                log.info("{} aplicado a {} (exclusivo) — éxito: {}", effect, defender.getName(), applied);
            } else {
                log.warn("Status effect desconocido {} para {}, omitido", effect, defender.getName());
            }
        }
    }

    private void processRecoil(AttackContext context) {
        if (context.getAttack().getDamageType() != DamageTypeEnum.RECOIL) return;

        int recoilCounters = context.getAttack().getBaseDamage() / 10;
        if (recoilCounters > 0) {
            context.getAttacker().addDamageCounters(recoilCounters);
            log.info("Recoil: {} recibe {} contadores ({} daño)",
                    context.getAttacker().getName(), recoilCounters, recoilCounters * 10);
        }
    }

    private void processKnockouts(AttackContext context) {
        GameState state = context.getGameState();

        if (knockoutProcessor.isKnockedOut(context.getDefender())) {
            PokemonCard defeated = context.getDefender();
            knockoutProcessor.discardAttachedCards(defeated, state);
            state.discardCard(defeated);
            log.info("KO: {} fuera de combate — cartas adjuntas y Pokémon descartados (premios pendientes)",
                    defeated.getName());
        }

        if (knockoutProcessor.isKnockedOut(context.getAttacker())) {
            PokemonCard defeated = context.getAttacker();
            knockoutProcessor.discardAttachedCards(defeated, state);
            state.discardCard(defeated);
            log.info("KO por recoil: {} fuera de combate — cartas adjuntas y Pokémon descartados (premios pendientes)",
                    defeated.getName());
        }
    }

    private void clearTemporaryEffects(AttackContext context) {
        // Modifiers in AttackContext are immutable per-attack and do not persist beyond this step.
        // Persistent status effects (PARALYZED, ASLEEP, BURNED, POISONED) are resolved in
        // BetweenTurnsPhase, not here.
        log.debug("Fin de ataque — atacante {} (status: {}), defensor {} (status: {})",
                context.getAttacker().getName(), context.getAttacker().getPrimaryStatus(),
                context.getDefender().getName(), context.getDefender().getPrimaryStatus());
    }
}
