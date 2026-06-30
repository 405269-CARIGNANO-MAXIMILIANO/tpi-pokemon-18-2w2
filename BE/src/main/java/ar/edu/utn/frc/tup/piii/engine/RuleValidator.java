package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.model.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.TrainerCard;
import ar.edu.utn.frc.tup.piii.engine.state.ActiveState;
import ar.edu.utn.frc.tup.piii.enums.TrainerTypeEnum;
import ar.edu.utn.frc.tup.piii.services.StatusEffectManagerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RuleValidator {

    private final EnergyValidator energyValidator;
    private final StatusEffectManagerService statusEffectManager;

    public ValidationResult validateAttack(PokemonCard attacker, Attack attack) {
        if (!statusEffectManager.canAttack(attacker)) {
            return ValidationResult.error(
                attacker.getName() + " cannot attack: " + attacker.getPrimaryStatus());
        }
        if (!energyValidator.hasEnoughEnergy(attacker, attack)) {
            return ValidationResult.error(
                "Not enough energy to use " + attack.getName()
                + ". Required: " + energyValidator.getRequiredEnergyTypes(attack)
                + ". Available: " + energyValidator.getCurrentEnergyTypes(attacker));
        }
        return ValidationResult.ok();
    }

    public ValidationResult validateRetreat(PokemonCard pokemon) {
        if (!statusEffectManager.canRetreat(pokemon)) {
            return ValidationResult.error(
                pokemon.getName() + " cannot retreat: " + pokemon.getPrimaryStatus());
        }
        return ValidationResult.ok();
    }

    public ValidationResult validateEvolve(PokemonCard pokemon, int currentTurn) {
        if (currentTurn == 1) {
            return ValidationResult.error(
                "Cannot evolve on the first turn of the game.");
        }
        if (pokemon.getEntryTurn() == currentTurn) {
            return ValidationResult.error(
                pokemon.getName() + " cannot evolve: it was put into play this turn.");
        }
        return ValidationResult.ok();
    }

    public ValidationResult validateAttachEnergy(boolean energyAttachedThisTurn) {
        if (energyAttachedThisTurn) {
            return ValidationResult.error("You already attached an Energy this turn.");
        }
        return ValidationResult.ok();
    }

    public ValidationResult validateSupporter(boolean supporterPlayedThisTurn) {
        if (supporterPlayedThisTurn) {
            return ValidationResult.error("You already played a Supporter this turn.");
        }
        return ValidationResult.ok();
    }

    public ValidationResult validateRetreatAction(boolean retreatedThisTurn) {
        if (retreatedThisTurn) {
            return ValidationResult.error("You already retreated your Active Pokémon this turn.");
        }
        return ValidationResult.ok();
    }

    /**
     * Validates subtype-level rules before playing a Trainer card.
     * Checks Supporter once-per-turn limit.
     */
    public ValidationResult validateTrainerPlay(TrainerCard card, ActiveState state) {
        if (card.getTrainerType() == TrainerTypeEnum.SUPPORTER
                && state.isSupporterPlayedThisTurn()) {
            return ValidationResult.error("You already played a Supporter this turn.");
        }
        return ValidationResult.ok();
    }

    /**
     * Validates that the target Pokémon does not already have a Tool equipped.
     */
    public ValidationResult validateTool(PokemonCard target) {
        if (target.getEquippedTool() != null) {
            return ValidationResult.error(
                    target.getName() + " already has a Tool equipped.");
        }
        return ValidationResult.ok();
    }
}
