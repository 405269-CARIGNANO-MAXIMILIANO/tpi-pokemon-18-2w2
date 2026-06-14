package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.engine.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.TurnManager;
import ar.edu.utn.frc.tup.piii.engine.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.services.GameEngineService;
import ar.edu.utn.frc.tup.piii.services.StatusEffectManagerService;
import org.springframework.stereotype.Service;

/**
 * Facade for the entire Game Engine.
 *
 * This is the only entry point for game logic. Services must call this class,
 * never the individual engine components directly.
 *
 * Coordinates: RuleValidator, DamageCalculator, StatusEffectManagerService,
 * VictoryConditionChecker, and TurnManager.
 */
@Service
public class GameEngineServiceImpl implements GameEngineService {

    private final RuleValidator ruleValidator;
    private final DamageCalculator damageCalculator;
    private final StatusEffectManagerService statusEffectManager;
    private final VictoryConditionChecker victoryConditionChecker;
    private final TurnManager turnManager;

    public GameEngineServiceImpl(
            RuleValidator ruleValidator,
            DamageCalculator damageCalculator,
            StatusEffectManagerService statusEffectManager,
            VictoryConditionChecker victoryConditionChecker,
            TurnManager turnManager) {
        this.ruleValidator = ruleValidator;
        this.damageCalculator = damageCalculator;
        this.statusEffectManager = statusEffectManager;
        this.victoryConditionChecker = victoryConditionChecker;
        this.turnManager = turnManager;
    }

    // TODO: implement game action methods (executeAttack, playCard, attachEnergy, retreat, etc.)
}
