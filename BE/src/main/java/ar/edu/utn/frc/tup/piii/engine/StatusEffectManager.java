package ar.edu.utn.frc.tup.piii.engine;

import org.springframework.stereotype.Service;

/**
 * Applies, resolves, and clears special conditions on Pokemon.
 *
 * Special conditions: Asleep, Confused, Burned, Paralyzed, Poisoned.
 *
 * Between-turns processing order (RF-01e):
 * 1. Poisoned
 * 2. Burned
 * 3. Asleep (coin flip)
 * 4. Paralyzed (auto-cure)
 *
 * Incompatibility rules:
 * - Asleep, Confused, and Paralyzed are mutually exclusive (latest replaces previous).
 * - Burned and Poisoned are independent and can coexist with any condition.
 *
 * Must be independently testable — coverage requirement: >= 90%.
 */
@Service
public class StatusEffectManager {

    // TODO: implement apply, resolve, clear, and between-turns processing methods
}
