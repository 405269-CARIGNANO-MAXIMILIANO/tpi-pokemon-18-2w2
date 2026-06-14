package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.engine.ExclusiveStatusHandler;
import ar.edu.utn.frc.tup.piii.engine.StackableStatusHandler;
import ar.edu.utn.frc.tup.piii.engine.model.StackableStatus;
import ar.edu.utn.frc.tup.piii.engine.model.StatusEffectResult;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.enums.CoinResultEnum;
import ar.edu.utn.frc.tup.piii.enums.StatusEffectEnum;
import ar.edu.utn.frc.tup.piii.services.CoinTossService;
import ar.edu.utn.frc.tup.piii.services.StatusEffectManagerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * PTCG-47: Orchestrates all status effect operations.
 * Delegates exclusivity rules to ExclusiveStatusHandler and stacking rules to StackableStatusHandler.
 *
 * Between-turns processing order (RF-01e):
 * 1. POISONED — 1 damage counter
 * 2. BURNED   — coin flip: TAILS = 2 damage counters
 * 3. ASLEEP   — coin flip: HEADS = wake up
 * 4. PARALYZED — auto-cure
 * CONFUSED is handled in the attack pipeline (PTCG-40), not here.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class StatusEffectManagerServiceImpl implements StatusEffectManagerService {

    private final CoinTossService coinTossService;
    private final ExclusiveStatusHandler exclusiveHandler;
    private final StackableStatusHandler stackableHandler;

    @Override
    public boolean addStatusEffect(PokemonCard pokemon, StatusEffectEnum effect) {
        if (!canAddStatusEffect(pokemon, effect)) return false;
        if (StackableStatus.isStackable(effect)) {
            return stackableHandler.applyStackableEffect(pokemon, effect);
        } else {
            return exclusiveHandler.applyExclusiveStatus(pokemon, effect);
        }
    }

    @Override
    public boolean canAddStatusEffect(PokemonCard pokemon, StatusEffectEnum effect) {
        return effect != StatusEffectEnum.NONE;
    }

    @Override
    public boolean removeStatusEffect(PokemonCard pokemon, StatusEffectEnum effect) {
        if (StackableStatus.isStackable(effect)) {
            return stackableHandler.removeStackableEffect(pokemon, effect);
        }
        if (pokemon.getPrimaryStatus() == effect) {
            pokemon.setPrimaryStatus(StatusEffectEnum.NONE);
            return true;
        }
        return false;
    }

    @Override
    public Set<StatusEffectEnum> getStatusEffects(PokemonCard pokemon) {
        Set<StatusEffectEnum> all = new HashSet<>();
        if (pokemon.getPrimaryStatus() != StatusEffectEnum.NONE) {
            all.add(pokemon.getPrimaryStatus());
        }
        for (StackableStatus s : pokemon.getStackableStatuses()) {
            all.add(s == StackableStatus.BURNED ? StatusEffectEnum.BURNED : StatusEffectEnum.POISONED);
        }
        return Collections.unmodifiableSet(all);
    }

    @Override
    public List<StatusEffectResult> processStatusEffects(PokemonCard pokemon) {
        List<StatusEffectResult> results = new ArrayList<>();

        if (stackableHandler.hasPoisoned(pokemon)) {
            pokemon.addDamageCounters(1);
            results.add(StatusEffectResult.damage(pokemon, StatusEffectEnum.POISONED, 1));
            log.debug("{}: POISONED → +1 contador", pokemon.getName());
        }

        if (stackableHandler.hasBurned(pokemon)) {
            CoinResultEnum flip = coinTossService.tossCoin();
            int counters = flip == CoinResultEnum.TAILS ? 2 : 0;
            if (counters > 0) pokemon.addDamageCounters(counters);
            results.add(StatusEffectResult.flip(pokemon, StatusEffectEnum.BURNED, counters, flip));
            log.debug("{}: BURNED → flip={}, +{} contadores", pokemon.getName(), flip, counters);
        }

        if (pokemon.getPrimaryStatus() == StatusEffectEnum.ASLEEP) {
            CoinResultEnum flip = coinTossService.tossCoin();
            if (flip == CoinResultEnum.HEADS) {
                pokemon.setPrimaryStatus(StatusEffectEnum.NONE);
                results.add(StatusEffectResult.cured(pokemon, StatusEffectEnum.ASLEEP));
                log.debug("{}: ASLEEP → despertó", pokemon.getName());
            } else {
                results.add(StatusEffectResult.flip(pokemon, StatusEffectEnum.ASLEEP, 0, flip));
                log.debug("{}: ASLEEP → sigue dormido", pokemon.getName());
            }
        }

        if (pokemon.getPrimaryStatus() == StatusEffectEnum.PARALYZED) {
            pokemon.setPrimaryStatus(StatusEffectEnum.NONE);
            results.add(StatusEffectResult.cured(pokemon, StatusEffectEnum.PARALYZED));
            log.debug("{}: PARALYZED → curado automáticamente", pokemon.getName());
        }

        return results;
    }

    @Override
    public boolean canAttack(PokemonCard pokemon) {
        StatusEffectEnum s = pokemon.getPrimaryStatus();
        return s != StatusEffectEnum.ASLEEP && s != StatusEffectEnum.PARALYZED;
    }

    @Override
    public boolean canRetreat(PokemonCard pokemon) {
        StatusEffectEnum s = pokemon.getPrimaryStatus();
        return s != StatusEffectEnum.ASLEEP && s != StatusEffectEnum.PARALYZED;
    }

    @Override
    public void clearAllStatuses(PokemonCard pokemon) {
        pokemon.setPrimaryStatus(StatusEffectEnum.NONE);
        pokemon.getStackableStatuses().clear();
        log.debug("{}: todos los efectos limpiados", pokemon.getName());
    }
}
