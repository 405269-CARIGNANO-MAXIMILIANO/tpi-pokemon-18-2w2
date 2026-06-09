package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.model.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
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
                attacker.getName() + " no puede atacar: " + attacker.getPrimaryStatus());
        }
        if (!energyValidator.hasEnoughEnergy(attacker, attack)) {
            return ValidationResult.error(
                "Energía insuficiente para usar " + attack.getName()
                + ". Requerido: " + energyValidator.getRequiredEnergyTypes(attack)
                + ". Disponible: " + energyValidator.getCurrentEnergyTypes(attacker));
        }
        return ValidationResult.ok();
    }

    public ValidationResult validateRetreat(PokemonCard pokemon) {
        if (!statusEffectManager.canRetreat(pokemon)) {
            return ValidationResult.error(
                pokemon.getName() + " no puede retirarse: " + pokemon.getPrimaryStatus());
        }
        return ValidationResult.ok();
    }

    public ValidationResult validateEvolve(PokemonCard pokemon, int currentTurn) {
        if (pokemon.getEntryTurn() == currentTurn) {
            return ValidationResult.error(
                "No podés evolucionar a " + pokemon.getName()
                + " en el mismo turno en que entró al juego.");
        }
        return ValidationResult.ok();
    }

    public ValidationResult validateAttachEnergy(boolean energyAttachedThisTurn) {
        if (energyAttachedThisTurn) {
            return ValidationResult.error("Ya uniste una Energía este turno.");
        }
        return ValidationResult.ok();
    }

    public ValidationResult validateSupporter(boolean supporterPlayedThisTurn) {
        if (supporterPlayedThisTurn) {
            return ValidationResult.error("Ya jugaste un Partidario este turno.");
        }
        return ValidationResult.ok();
    }

    public ValidationResult validateRetreatAction(boolean retreatedThisTurn) {
        if (retreatedThisTurn) {
            return ValidationResult.error("Ya retiraste tu Pokémon Activo este turno.");
        }
        return ValidationResult.ok();
    }
}
