package ar.edu.utn.frc.tup.piii.services;

import java.util.UUID;

public interface AiPlayerService {

    void playAiTurnIfNeeded(UUID gameId);

    void endHumanTurn(UUID gameId, UUID humanPlayerId);

    void humanAttack(UUID gameId, UUID humanPlayerId, String attackName);
}
