package ar.edu.utn.frc.tup.piii.engine.observer.events;

import ar.edu.utn.frc.tup.piii.enums.StatusEffectEnum;
import java.util.UUID;

public record StatusEffectEvent(UUID gameId, UUID pokemonId, StatusEffectEnum effect, boolean applied) {}
