package ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;

import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import java.util.UUID;

public record TurnPhaseEvent(UUID gameId, UUID playerId, TurnPhaseTypeEnum phase) {}
