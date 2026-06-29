package ar.edu.utn.frc.tup.piii.engine.strategy.trainer;

import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect.CassiusEffect;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect.EvosodaEffect;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect.GreatBallEffect;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect.MaxReviveEffect;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect.ProfessorSycamoreEffect;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect.ProfessorsLetterEffect;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect.RedCardEffect;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect.RollerSkatesEffect;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect.ShaunaEffect;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect.SuperPotionEffect;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect.TeamFlareGruntEffect;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

/**
 * Maps Trainer card names to their effect implementations.
 * Cards not present in the registry are played without effect (current behavior is preserved).
 */
@Component
public class TrainerEffectRegistry {

    private final Map<String, TrainerCardEffect> effects = Map.ofEntries(
            Map.entry("Shauna",             new ShaunaEffect()),
            Map.entry("Professor Sycamore", new ProfessorSycamoreEffect()),
            Map.entry("Cassius",            new CassiusEffect()),
            Map.entry("Roller Skates",      new RollerSkatesEffect()),
            Map.entry("Super Potion",       new SuperPotionEffect()),
            Map.entry("Professor's Letter", new ProfessorsLetterEffect()),
            Map.entry("Team Flare Grunt",   new TeamFlareGruntEffect()),
            Map.entry("Red Card",           new RedCardEffect()),
            Map.entry("Max Revive",         new MaxReviveEffect()),
            Map.entry("Great Ball",         new GreatBallEffect()),
            Map.entry("Evosoda",            new EvosodaEffect())
    );

    public Optional<TrainerCardEffect> find(String cardName) {
        return Optional.ofNullable(effects.get(cardName));
    }
}
