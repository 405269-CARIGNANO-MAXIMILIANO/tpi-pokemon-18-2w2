package ar.edu.utn.frc.tup.piii.engine;

import org.springframework.stereotype.Service;

/**
 * Detects win and loss conditions after each game action.
 *
 * Victory conditions (RF-01f):
 * - Prize cards: a player takes their last prize card.
 * - Total knockout: the opponent has no Pokemon left to replace the active one.
 * - Empty deck: a player cannot draw at the start of their turn.
 * - Sudden Death: both victory conditions occur simultaneously — restart with 1 prize card each.
 */
@Service
public class VictoryConditionChecker {

    // TODO: implement check(gameState) method returning Optional<Winner>
}
