package ar.edu.utn.frc.tup.piii.engine.observer.events;

import java.util.UUID;

public record DrawCardEvent(UUID gameId, UUID playerId, String cardId) {}
