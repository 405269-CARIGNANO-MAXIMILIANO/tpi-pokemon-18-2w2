package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.model.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.DamageTypeEnum;
import ar.edu.utn.frc.tup.piii.services.StatusEffectManagerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RuleValidatorTest {

    private StatusEffectManagerService statusEffectManager;
    private EnergyValidator energyValidator;
    private RuleValidator validator;

    @BeforeEach
    void setUp() {
        statusEffectManager = mock(StatusEffectManagerService.class);
        energyValidator = mock(EnergyValidator.class);
        validator = new RuleValidator(energyValidator, statusEffectManager);
    }

    // ── validateAttack ───────────────────────────────────────────

    @Test
    void validateAttack_canAttackAndHasEnergy_ok() {
        PokemonCard pokemon = pokemon();
        Attack attack = attack();
        when(statusEffectManager.canAttack(pokemon)).thenReturn(true);
        when(energyValidator.hasEnoughEnergy(pokemon, attack)).thenReturn(true);

        assertTrue(validator.validateAttack(pokemon, attack).isValid());
    }

    @Test
    void validateAttack_cannotAttack_error() {
        PokemonCard pokemon = pokemon();
        Attack attack = attack();
        when(statusEffectManager.canAttack(pokemon)).thenReturn(false);

        ValidationResult result = validator.validateAttack(pokemon, attack);
        assertFalse(result.isValid());
    }

    @Test
    void validateAttack_canAttackButNoEnergy_error() {
        PokemonCard pokemon = pokemon();
        Attack attack = attack();
        when(statusEffectManager.canAttack(pokemon)).thenReturn(true);
        when(energyValidator.hasEnoughEnergy(pokemon, attack)).thenReturn(false);
        when(energyValidator.getRequiredEnergyTypes(attack)).thenReturn(Map.of());
        when(energyValidator.getCurrentEnergyTypes(pokemon)).thenReturn(Map.of());

        ValidationResult result = validator.validateAttack(pokemon, attack);
        assertFalse(result.isValid());
    }

    // ── validateRetreat ─────────────────────────────────────────

    @Test
    void validateRetreat_canRetreat_ok() {
        PokemonCard pokemon = pokemon();
        when(statusEffectManager.canRetreat(pokemon)).thenReturn(true);

        assertTrue(validator.validateRetreat(pokemon).isValid());
    }

    @Test
    void validateRetreat_cannotRetreat_error() {
        PokemonCard pokemon = pokemon();
        when(statusEffectManager.canRetreat(pokemon)).thenReturn(false);

        assertFalse(validator.validateRetreat(pokemon).isValid());
    }

    // ── validateEvolve ───────────────────────────────────────────

    @Test
    void validateEvolve_differentTurn_ok() {
        PokemonCard pokemon = pokemon();
        pokemon.setEntryTurn(1);

        assertTrue(validator.validateEvolve(pokemon, 2).isValid());
    }

    @Test
    void validateEvolve_sameTurn_error() {
        PokemonCard pokemon = pokemon();
        pokemon.setEntryTurn(3);

        assertFalse(validator.validateEvolve(pokemon, 3).isValid());
    }

    // ── validateAttachEnergy ─────────────────────────────────────

    @Test
    void validateAttachEnergy_notAttachedYet_ok() {
        assertTrue(validator.validateAttachEnergy(false).isValid());
    }

    @Test
    void validateAttachEnergy_alreadyAttached_error() {
        assertFalse(validator.validateAttachEnergy(true).isValid());
    }

    // ── validateSupporter ────────────────────────────────────────

    @Test
    void validateSupporter_notPlayedYet_ok() {
        assertTrue(validator.validateSupporter(false).isValid());
    }

    @Test
    void validateSupporter_alreadyPlayed_error() {
        assertFalse(validator.validateSupporter(true).isValid());
    }

    // ── validateRetreatAction ────────────────────────────────────

    @Test
    void validateRetreatAction_notRetreatedYet_ok() {
        assertTrue(validator.validateRetreatAction(false).isValid());
    }

    @Test
    void validateRetreatAction_alreadyRetreated_error() {
        assertFalse(validator.validateRetreatAction(true).isValid());
    }

    // ── helpers ──────────────────────────────────────────────────

    private PokemonCard pokemon() {
        return new PokemonCard("id", "TestMon", CardTypeEnum.COLORLESS, List.of(), false, 60,
                List.of(), null, null, PokemonStage.BASIC);
    }

    private Attack attack() {
        return new Attack("Scratch", 30, Map.of(), null, List.of(), DamageTypeEnum.NORMAL);
    }
}
