package ar.edu.utn.frc.tup.piii.engine.observer.events;

import ar.edu.utn.frc.tup.piii.enums.VictoryReasonEnum;
import java.util.UUID;

public record GameEndEvent(UUID gameId, UUID winnerId, UUID loserId, VictoryReasonEnum reason) {}
