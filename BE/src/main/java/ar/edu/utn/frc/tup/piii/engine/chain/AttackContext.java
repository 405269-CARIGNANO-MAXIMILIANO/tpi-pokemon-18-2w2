package ar.edu.utn.frc.tup.piii.engine.chain;

import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.enums.CoinResultEnum;
import ar.edu.utn.frc.tup.piii.enums.StatusEffectEnum;
import ar.edu.utn.frc.tup.piii.enums.StepResultEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Carries the shared state of an attack resolution across all pipeline steps.
 * Immutable: each with* method returns a new instance rather than mutating the current one.
 */
@Getter
@ToString
@EqualsAndHashCode
@Builder(toBuilder = true)
public class AttackContext {

    private final PokemonCard attacker;
    private final PokemonCard defender;
    private final Attack attack;
    private final GameState gameState;

    @Builder.Default
    private final List<DamageModifier> modifiers = List.of();

    @Builder.Default
    private final Map<String, CoinResultEnum> coinFlips = Map.of();

    @Builder.Default
    private final BigDecimal damage = BigDecimal.ZERO;

    @Builder.Default
    private final StepResultEnum stepResult = StepResultEnum.CONTINUE;

    @Builder.Default
    private final int headsCount = 0;

    public static AttackContext fromGameState(
            GameState gameState,
            UUID attackerId,
            UUID defenderId,
            String attackName) {

        PokemonCard attacker = gameState.findPokemonById(attackerId)
            .orElseThrow(() -> new IllegalArgumentException("Attacker no encontrado: " + attackerId));

        PokemonCard defender = gameState.findPokemonById(defenderId)
            .orElseThrow(() -> new IllegalArgumentException("Defender no encontrado: " + defenderId));

        Attack attack = attacker.getAttacks().stream()
            .filter(a -> a.getName().equals(attackName))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException(
                "El ataque '" + attackName + "' no pertenece a " + attacker.getName()));

        if (gameState.getCurrentPhase() != TurnPhaseTypeEnum.ATTACK) {
            throw new IllegalStateException(
                "No se puede crear un AttackContext fuera de la fase ATTACK. Fase actual: "
                + gameState.getCurrentPhase());
        }

        return AttackContext.builder()
            .attacker(attacker)
            .defender(defender)
            .attack(attack)
            .gameState(gameState)
            .build();
    }

    public AttackContext withModifier(DamageModifier mod) {
        List<DamageModifier> updated = new ArrayList<>(this.modifiers);
        updated.add(mod);
        return this.toBuilder().modifiers(Collections.unmodifiableList(updated)).build();
    }

    public AttackContext withCoinFlip(String key, CoinResultEnum result) {
        Map<String, CoinResultEnum> updated = new HashMap<>(this.coinFlips);
        updated.put(key, result);
        return this.toBuilder().coinFlips(Collections.unmodifiableMap(updated)).build();
    }

    public AttackContext withDamage(BigDecimal newDamage) {
        return this.toBuilder().damage(newDamage).build();
    }

    public AttackContext withStepResult(StepResultEnum result) {
        return this.toBuilder().stepResult(result).build();
    }

    public boolean attackerIsConfused() {
        return attacker.getPrimaryStatus() == StatusEffectEnum.CONFUSED;
    }

    public boolean wasConfusionCoinFlipLost() {
        return CoinResultEnum.TAILS.equals(coinFlips.get("confusion"));
    }

    public BigDecimal getTotalDamageWithModifiers() {
        return modifiers.stream()
            .reduce(damage, (dmg, mod) -> mod.apply(dmg), BigDecimal::add);
    }
}
