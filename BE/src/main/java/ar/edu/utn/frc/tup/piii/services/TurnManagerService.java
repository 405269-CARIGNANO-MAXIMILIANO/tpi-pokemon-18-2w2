package ar.edu.utn.frc.tup.piii.services;

import org.springframework.stereotype.Service;

/**
 * Controls turn phases and transitions.
 *
 * Turn phase cycle (RF-01b):
 * DRAW → MAIN → ATTACK → BETWEEN_TURNS
 *
 * Uses the State pattern — each phase is a TurnPhase implementation.
 * See engine/state/turn/ for phase implementations.
 */
@Service
public class TurnManagerService {

    // TODO: implement phase transition methods and turn flag tracking
    // Flags: energyAttachedThisTurn, retreatedThisTurn, supporterPlayedThisTurn
}
