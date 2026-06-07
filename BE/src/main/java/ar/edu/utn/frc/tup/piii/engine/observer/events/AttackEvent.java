package ar.edu.utn.frc.tup.piii.engine.observer.events;

import java.util.UUID;

public record AttackEvent(UUID gameId, UUID attackerId, UUID defenderId, String attackName, int damage) {}
