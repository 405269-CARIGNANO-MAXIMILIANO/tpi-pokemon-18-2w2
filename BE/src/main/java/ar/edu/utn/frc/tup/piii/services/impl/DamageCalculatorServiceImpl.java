package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.services.DamageCalculatorService;
import org.springframework.stereotype.Service;

/**
 * Calculates the final damage applied to a defending Pokemon.
 *
 * Sequence (RF-01c step 6):
 * 1. Base damage from the attack card
 * 2. Trainer/effect modifiers on the attacker
 * 3. Apply weakness (x2)
 * 4. Apply resistance (-20, minimum 0)
 * 5. Modifiers on the defender
 * 6. Place 1 damage counter per 10 damage points
 *
 * Must be independently testable — coverage requirement: >= 90%.
 */
@Service
public class DamageCalculatorServiceImpl implements DamageCalculatorService {

    // TODO: implement calculate(attacker, defender, gameState) method
}
