package ar.edu.utn.frc.tup.piii.engine.strategy.trainer;

import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect.CassiusEffect;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect.ProfessorSycamoreEffect;
import ar.edu.utn.frc.tup.piii.engine.strategy.trainer.effect.ProfessorsLetterEffect;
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

    private final Map<String, TrainerCardEffect> effects = Map.of(
            "Shauna",              new ShaunaEffect(),
            "Professor Sycamore", new ProfessorSycamoreEffect(),
            "Cassius",             new CassiusEffect(),
            "Roller Skates",       new RollerSkatesEffect(),
            "Super Potion",        new SuperPotionEffect(),
            "Professor's Letter",  new ProfessorsLetterEffect(),
            "Team Flare Grunt",    new TeamFlareGruntEffect()
    );

    public Optional<TrainerCardEffect> find(String cardName) {
        return Optional.ofNullable(effects.get(cardName));
    }
}
