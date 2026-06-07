package ar.edu.utn.frc.tup.piii.engine.chain.handlers;

import ar.edu.utn.frc.tup.piii.engine.EnergyValidator;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackHandler;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackPipelineException;
import ar.edu.utn.frc.tup.piii.engine.chain.InsufficientEnergyException;
import ar.edu.utn.frc.tup.piii.enums.StatusEffectEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Step 1 — Verifies the Active Pokemon has the required Energy for the announced attack.
 * Stops the chain if energy requirements are not met, or if the attacker is Paralyzed/Asleep.
 */
@Component
@RequiredArgsConstructor
public class EnergyValidationHandler extends AttackHandler {

    private final EnergyValidator energyValidator;

    @Override
    public AttackContext handle(AttackContext ctx) {
        if (ctx.getAttacker() == null || ctx.getAttack() == null) {
            throw new AttackPipelineException("AttackContext incompleto: attacker o attack es null", ctx);
        }

        if (!energyValidator.hasEnoughEnergy(ctx.getAttacker(), ctx.getAttack())) {
            String required = ctx.getAttack().getEnergyCost().toString();
            String available = energyValidator.getCurrentEnergyTypes(ctx.getAttacker()).toString();
            throw new InsufficientEnergyException(
                "No podés usar " + ctx.getAttack().getName()
                    + ". Requerido: " + required
                    + ". Disponible: " + available,
                ctx);
        }

        StatusEffectEnum status = ctx.getAttacker().getPrimaryStatus();
        if (status == StatusEffectEnum.PARALYZED || status == StatusEffectEnum.ASLEEP) {
            throw new AttackPipelineException(
                ctx.getAttacker().getName() + " no puede atacar: " + status, ctx);
        }

        return next != null ? next.handle(ctx) : ctx;
    }
}
