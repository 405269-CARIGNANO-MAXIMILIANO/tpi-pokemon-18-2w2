package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.engine.model.StatusEffectResult;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.enums.StatusEffectEnum;

import java.util.List;
import java.util.Set;

/**
 * Contract for orchestrating all status effect operations on Pokemon cards.
 */
public interface StatusEffectManagerService {

    boolean addStatusEffect(PokemonCard pokemon, StatusEffectEnum effect);

    boolean canAddStatusEffect(PokemonCard pokemon, StatusEffectEnum effect);

    boolean removeStatusEffect(PokemonCard pokemon, StatusEffectEnum effect);

    Set<StatusEffectEnum> getStatusEffects(PokemonCard pokemon);

    List<StatusEffectResult> processStatusEffects(PokemonCard pokemon);

    boolean canAttack(PokemonCard pokemon);

    boolean canRetreat(PokemonCard pokemon);

    void clearAllStatuses(PokemonCard pokemon);
}
