package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.coin.CoinResult;
import ar.edu.utn.frc.tup.piii.engine.model.StackableStatus;
import ar.edu.utn.frc.tup.piii.engine.model.StatusEffect;
import ar.edu.utn.frc.tup.piii.engine.model.StatusEffectResult;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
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
public class StatusEffectManagerService {

    private final CoinTossService coinTossService;
    private final ExclusiveStatusHandler exclusiveHandler;
    private final StackableStatusHandler stackableHandler;

    // ── Apply / Remove ───────────────────────────────────────────

    /**
     * Single entry point for applying any status effect.
     * Delegates to the correct handler based on the effect type.
     */
    public boolean addStatusEffect(PokemonCard pokemon, StatusEffect effect) {
        if (!canAddStatusEffect(pokemon, effect)) return false;

        if (StackableStatus.isStackable(effect)) {
            return stackableHandler.applyStackableEffect(pokemon, effect);
        } else {
            return exclusiveHandler.applyExclusiveStatus(pokemon, effect);
        }
    }

    public boolean canAddStatusEffect(PokemonCard pokemon, StatusEffect effect) {
        return effect != StatusEffect.NONE;
    }

    public boolean removeStatusEffect(PokemonCard pokemon, StatusEffect effect) {
        if (StackableStatus.isStackable(effect)) {
            return stackableHandler.removeStackableEffect(pokemon, effect);
        }
        if (pokemon.getPrimaryStatus() == effect) {
            pokemon.setPrimaryStatus(StatusEffect.NONE);
            return true;
        }
        return false;
    }

    /**
     * Returns all active effects (exclusive + stackable).
     */
    public Set<StatusEffect> getStatusEffects(PokemonCard pokemon) {
        Set<StatusEffect> all = new HashSet<>();

        if (pokemon.getPrimaryStatus() != StatusEffect.NONE) {
            all.add(pokemon.getPrimaryStatus());
        }
        for (StackableStatus s : pokemon.getStackableStatuses()) {
            all.add(s == StackableStatus.BURNED ? StatusEffect.BURNED : StatusEffect.POISONED);
        }
        return Collections.unmodifiableSet(all);
    }

    // ── Between-turns processing ─────────────────────────────────

    public List<StatusEffectResult> processStatusEffects(PokemonCard pokemon) {
        List<StatusEffectResult> results = new ArrayList<>();

        // 1. POISONED — 1 damage counter, no coin
        if (stackableHandler.hasPoisoned(pokemon)) {
            pokemon.addDamageCounters(1);
            results.add(StatusEffectResult.damage(pokemon, StatusEffect.POISONED, 1));
            log.debug("{}: POISONED → +1 contador", pokemon.getName());
        }

        // 2. BURNED — TAILS = 2 damage counters, HEADS = no damage
        if (stackableHandler.hasBurned(pokemon)) {
            CoinResult flip = coinTossService.tossCoin();
            int counters = flip == CoinResult.TAILS ? 2 : 0;
            if (counters > 0) pokemon.addDamageCounters(counters);
            results.add(StatusEffectResult.flip(pokemon, StatusEffect.BURNED, counters, flip));
            log.debug("{}: BURNED → flip={}, +{} contadores", pokemon.getName(), flip, counters);
        }

        // 3. ASLEEP — HEADS = wake up, TAILS = stays asleep
        if (pokemon.getPrimaryStatus() == StatusEffect.ASLEEP) {
            CoinResult flip = coinTossService.tossCoin();
            if (flip == CoinResult.HEADS) {
                pokemon.setPrimaryStatus(StatusEffect.NONE);
                results.add(StatusEffectResult.cured(pokemon, StatusEffect.ASLEEP));
                log.debug("{}: ASLEEP → despertó", pokemon.getName());
            } else {
                results.add(StatusEffectResult.flip(pokemon, StatusEffect.ASLEEP, 0, flip));
                log.debug("{}: ASLEEP → sigue dormido", pokemon.getName());
            }
        }

        // 4. PARALYZED — auto-cure, no coin
        if (pokemon.getPrimaryStatus() == StatusEffect.PARALYZED) {
            pokemon.setPrimaryStatus(StatusEffect.NONE);
            results.add(StatusEffectResult.cured(pokemon, StatusEffect.PARALYZED));
            log.debug("{}: PARALYZED → curado automáticamente", pokemon.getName());
        }

        // CONFUSED is handled in ConfusionStep (PTCG-40)

        return results;
    }

    // ── Helpers used by RuleValidator (PTCG-57) ─────────────────

    public boolean canAttack(PokemonCard pokemon) {
        StatusEffect s = pokemon.getPrimaryStatus();
        return s != StatusEffect.ASLEEP && s != StatusEffect.PARALYZED;
    }

    public boolean canRetreat(PokemonCard pokemon) {
        StatusEffect s = pokemon.getPrimaryStatus();
        return s != StatusEffect.ASLEEP && s != StatusEffect.PARALYZED;
    }

    /**
     * Clears all effects — used when a Pokemon retreats or evolves.
     */
    public void clearAllStatuses(PokemonCard pokemon) {
        pokemon.setPrimaryStatus(StatusEffect.NONE);
        pokemon.getStackableStatuses().clear();
        log.debug("{}: todos los efectos limpiados", pokemon.getName());
    }
}
