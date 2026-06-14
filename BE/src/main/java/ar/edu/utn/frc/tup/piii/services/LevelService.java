package ar.edu.utn.frc.tup.piii.services;

import java.util.UUID;

/**
 * Contract for player experience and level progression.
 */
public interface LevelService {

    boolean addExperience(UUID playerId, int xpToAdd);

    int calculateXpForNextLevel(int level);
}
