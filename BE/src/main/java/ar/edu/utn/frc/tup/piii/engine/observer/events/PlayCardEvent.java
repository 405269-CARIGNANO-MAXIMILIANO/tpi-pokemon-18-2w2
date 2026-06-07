package ar.edu.utn.frc.tup.piii.engine.observer.events;

import java.util.UUID;

public record PlayCardEvent(UUID gameId, UUID playerId, String cardId, String cardName) {}
