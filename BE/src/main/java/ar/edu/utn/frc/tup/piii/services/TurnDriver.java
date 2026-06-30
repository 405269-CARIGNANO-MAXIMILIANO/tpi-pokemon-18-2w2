package ar.edu.utn.frc.tup.piii.services;

import java.util.UUID;

public interface TurnDriver {

    void advanceTurn(UUID gameId, UUID playerId, boolean tryAttack, String attackName);

    void advanceTurn(UUID gameId, UUID playerId, boolean tryAttack, String attackName, boolean autoAttachEnergy);
}
