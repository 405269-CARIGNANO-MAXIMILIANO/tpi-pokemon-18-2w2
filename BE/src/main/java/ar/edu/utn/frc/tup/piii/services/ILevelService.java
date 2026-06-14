package ar.edu.utn.frc.tup.piii.services;

import java.util.UUID;

public interface ILevelService {
    boolean addExperience(UUID playerId, int xpToAdd);
    int calculateXpForNextLevel(int level);
}
