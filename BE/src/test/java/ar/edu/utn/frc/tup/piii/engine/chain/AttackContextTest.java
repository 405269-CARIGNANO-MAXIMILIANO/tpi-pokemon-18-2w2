package ar.edu.utn.frc.tup.piii.engine.chain;

import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.CoinResultEnum;
import ar.edu.utn.frc.tup.piii.enums.DamageTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.StatusEffectEnum;
import ar.edu.utn.frc.tup.piii.enums.StepResultEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/**
 * Tests for AttackContext — covers fromGameState branches and with* helpers.
 */
import org.mockito.quality.Strictness;
import org.mockito.junit.jupiter.MockitoSettings;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AttackContextTest {

    @Mock GameState gameState;

    private PokemonCard buildPokemon(String id, String name) {
        Attack attack = new Attack("Tackle", 20, Map.of(), null, List.of(), DamageTypeEnum.NORMAL);
        return new PokemonCard(id, name, CardTypeEnum.FIRE, List.of(), false,
                60, List.of(attack), null, null, PokemonStage.BASIC);
    }

    private PokemonCard buildPokemonNoAttacks(String id, String name) {
        return new PokemonCard(id, name, CardTypeEnum.FIRE, List.of(), false,
                60, List.of(), null, null, PokemonStage.BASIC);
    }

    // ── fromGameState ─────────────────────────────────────────────────────────

    @Test
    void fromGameState_attackerNotFound_throwsIllegalArgument() {
        UUID attackerId = UUID.randomUUID();
        UUID defenderId = UUID.randomUUID();
        when(gameState.findPokemonById(attackerId)).thenReturn(Optional.empty());
        when(gameState.getCurrentPhase()).thenReturn(TurnPhaseTypeEnum.ATTACK);

        assertThatThrownBy(() -> AttackContext.fromGameState(gameState, attackerId, defenderId, "Tackle"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Attacker no encontrado");
    }

    @Test
    void fromGameState_defenderNotFound_throwsIllegalArgument() {
        UUID attackerId = UUID.randomUUID();
        UUID defenderId = UUID.randomUUID();
        PokemonCard attacker = buildPokemon(attackerId.toString(), "Charmander");
        when(gameState.findPokemonById(attackerId)).thenReturn(Optional.of(attacker));
        when(gameState.findPokemonById(defenderId)).thenReturn(Optional.empty());
        when(gameState.getCurrentPhase()).thenReturn(TurnPhaseTypeEnum.ATTACK);

        assertThatThrownBy(() -> AttackContext.fromGameState(gameState, attackerId, defenderId, "Tackle"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Defender no encontrado");
    }

    @Test
    void fromGameState_attackNotFound_throwsIllegalArgument() {
        UUID attackerId = UUID.randomUUID();
        UUID defenderId = UUID.randomUUID();
        PokemonCard attacker = buildPokemon(attackerId.toString(), "Charmander");
        PokemonCard defender = buildPokemon(defenderId.toString(), "Squirtle");
        when(gameState.findPokemonById(attackerId)).thenReturn(Optional.of(attacker));
        when(gameState.findPokemonById(defenderId)).thenReturn(Optional.of(defender));
        when(gameState.getCurrentPhase()).thenReturn(TurnPhaseTypeEnum.ATTACK);

        assertThatThrownBy(() -> AttackContext.fromGameState(gameState, attackerId, defenderId, "NonExistentMove"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("no pertenece");
    }

    @Test
    void fromGameState_wrongPhase_throwsIllegalState() {
        UUID attackerId = UUID.randomUUID();
        UUID defenderId = UUID.randomUUID();
        when(gameState.getCurrentPhase()).thenReturn(TurnPhaseTypeEnum.MAIN);

        // findPokemonById gets called only when phase is valid; phase is checked before that
        // Actually looking at the code: phase is checked AFTER finding pokemon.
        // Let's make both found so we can test the phase check.
        PokemonCard attacker = buildPokemon(attackerId.toString(), "Charmander");
        PokemonCard defender = buildPokemon(defenderId.toString(), "Squirtle");
        when(gameState.findPokemonById(attackerId)).thenReturn(Optional.of(attacker));
        when(gameState.findPokemonById(defenderId)).thenReturn(Optional.of(defender));
        when(gameState.getCurrentPhase()).thenReturn(TurnPhaseTypeEnum.MAIN);

        assertThatThrownBy(() -> AttackContext.fromGameState(gameState, attackerId, defenderId, "Tackle"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No se puede crear un AttackContext fuera de la fase ATTACK");
    }

    @Test
    void fromGameState_valid_returnsPopulatedContext() {
        UUID attackerId = UUID.randomUUID();
        UUID defenderId = UUID.randomUUID();
        PokemonCard attacker = buildPokemon(attackerId.toString(), "Charmander");
        PokemonCard defender = buildPokemon(defenderId.toString(), "Squirtle");
        when(gameState.findPokemonById(attackerId)).thenReturn(Optional.of(attacker));
        when(gameState.findPokemonById(defenderId)).thenReturn(Optional.of(defender));
        when(gameState.getCurrentPhase()).thenReturn(TurnPhaseTypeEnum.ATTACK);

        AttackContext ctx = AttackContext.fromGameState(gameState, attackerId, defenderId, "Tackle");

        assertThat(ctx.getAttacker()).isEqualTo(attacker);
        assertThat(ctx.getDefender()).isEqualTo(defender);
        assertThat(ctx.getAttack().getName()).isEqualTo("Tackle");
        assertThat(ctx.getStepResult()).isEqualTo(StepResultEnum.CONTINUE);
    }

    // ── with* helpers ─────────────────────────────────────────────────────────

    @Test
    void withModifier_addsModifierAndReturnsCopy() {
        AttackContext ctx = AttackContext.builder()
                .attacker(buildPokemonNoAttacks("a", "A"))
                .defender(buildPokemonNoAttacks("d", "D"))
                .attack(new Attack("Move", 10, Map.of(), null, List.of(), DamageTypeEnum.NORMAL))
                .gameState(gameState)
                .build();

        DamageModifier mod = dmg -> dmg.add(BigDecimal.TEN);
        AttackContext ctx2 = ctx.withModifier(mod);

        assertThat(ctx2.getModifiers()).hasSize(1);
        assertThat(ctx.getModifiers()).isEmpty(); // original unchanged
    }

    @Test
    void withCoinFlip_storesCoinResult() {
        AttackContext ctx = AttackContext.builder()
                .attacker(buildPokemonNoAttacks("a", "A"))
                .defender(buildPokemonNoAttacks("d", "D"))
                .attack(new Attack("Move", 10, Map.of(), null, List.of(), DamageTypeEnum.NORMAL))
                .gameState(gameState)
                .build();

        AttackContext ctx2 = ctx.withCoinFlip("confusion", CoinResultEnum.TAILS);

        assertThat(ctx2.getCoinFlips()).containsEntry("confusion", CoinResultEnum.TAILS);
        assertThat(ctx2.wasConfusionCoinFlipLost()).isTrue();
    }

    @Test
    void withCoinFlip_heads_wasConfusionCoinFlipLostReturnsFalse() {
        AttackContext ctx = AttackContext.builder()
                .attacker(buildPokemonNoAttacks("a", "A"))
                .defender(buildPokemonNoAttacks("d", "D"))
                .attack(new Attack("Move", 10, Map.of(), null, List.of(), DamageTypeEnum.NORMAL))
                .gameState(gameState)
                .build();

        AttackContext ctx2 = ctx.withCoinFlip("confusion", CoinResultEnum.HEADS);
        assertThat(ctx2.wasConfusionCoinFlipLost()).isFalse();
    }

    @Test
    void wasConfusionCoinFlipLost_noFlipAtAll_returnsFalse() {
        AttackContext ctx = AttackContext.builder()
                .attacker(buildPokemonNoAttacks("a", "A"))
                .defender(buildPokemonNoAttacks("d", "D"))
                .attack(new Attack("Move", 10, Map.of(), null, List.of(), DamageTypeEnum.NORMAL))
                .gameState(gameState)
                .build();

        assertThat(ctx.wasConfusionCoinFlipLost()).isFalse();
    }

    @Test
    void attackerIsConfused_whenConfused_returnsTrue() {
        PokemonCard confused = buildPokemonNoAttacks("a", "Confused");
        confused.setPrimaryStatus(StatusEffectEnum.CONFUSED);
        AttackContext ctx = AttackContext.builder()
                .attacker(confused)
                .defender(buildPokemonNoAttacks("d", "D"))
                .attack(new Attack("Move", 10, Map.of(), null, List.of(), DamageTypeEnum.NORMAL))
                .gameState(gameState)
                .build();

        assertThat(ctx.attackerIsConfused()).isTrue();
    }

    @Test
    void attackerIsConfused_whenNotConfused_returnsFalse() {
        PokemonCard normal = buildPokemonNoAttacks("a", "Normal");
        AttackContext ctx = AttackContext.builder()
                .attacker(normal)
                .defender(buildPokemonNoAttacks("d", "D"))
                .attack(new Attack("Move", 10, Map.of(), null, List.of(), DamageTypeEnum.NORMAL))
                .gameState(gameState)
                .build();

        assertThat(ctx.attackerIsConfused()).isFalse();
    }

    @Test
    void getTotalDamageWithModifiers_noModifiers_returnsDamage() {
        AttackContext ctx = AttackContext.builder()
                .attacker(buildPokemonNoAttacks("a", "A"))
                .defender(buildPokemonNoAttacks("d", "D"))
                .attack(new Attack("Move", 10, Map.of(), null, List.of(), DamageTypeEnum.NORMAL))
                .gameState(gameState)
                .damage(BigDecimal.valueOf(30))
                .build();

        assertThat(ctx.getTotalDamageWithModifiers()).isEqualByComparingTo(BigDecimal.valueOf(30));
    }

    @Test
    void getTotalDamageWithModifiers_withModifier_appliesModifier() {
        AttackContext ctx = AttackContext.builder()
                .attacker(buildPokemonNoAttacks("a", "A"))
                .defender(buildPokemonNoAttacks("d", "D"))
                .attack(new Attack("Move", 10, Map.of(), null, List.of(), DamageTypeEnum.NORMAL))
                .gameState(gameState)
                .damage(BigDecimal.valueOf(30))
                .build();

        DamageModifier doubler = dmg -> dmg.multiply(BigDecimal.valueOf(2));
        AttackContext ctx2 = ctx.withModifier(doubler);

        assertThat(ctx2.getTotalDamageWithModifiers()).isEqualByComparingTo(BigDecimal.valueOf(60));
    }

    @Test
    void withDamage_returnsCopyAndUpdatedDamage() {
        AttackContext ctx = AttackContext.builder()
                .attacker(buildPokemonNoAttacks("a", "A"))
                .defender(buildPokemonNoAttacks("d", "D"))
                .attack(new Attack("Move", 10, Map.of(), null, List.of(), DamageTypeEnum.NORMAL))
                .gameState(gameState)
                .damage(BigDecimal.valueOf(10))
                .build();

        AttackContext updated = ctx.withDamage(BigDecimal.valueOf(50));
        assertThat(updated.getDamage()).isEqualByComparingTo(BigDecimal.valueOf(50));
        assertThat(ctx.getDamage()).isEqualByComparingTo(BigDecimal.valueOf(10));
    }

    @Test
    void withStepResult_returnsCopyAndUpdatedStepResult() {
        AttackContext ctx = AttackContext.builder()
                .attacker(buildPokemonNoAttacks("a", "A"))
                .defender(buildPokemonNoAttacks("d", "D"))
                .attack(new Attack("Move", 10, Map.of(), null, List.of(), DamageTypeEnum.NORMAL))
                .gameState(gameState)
                .stepResult(StepResultEnum.CONTINUE)
                .build();

        AttackContext updated = ctx.withStepResult(StepResultEnum.TERMINATE);
        assertThat(updated.getStepResult()).isEqualTo(StepResultEnum.TERMINATE);
        assertThat(ctx.getStepResult()).isEqualTo(StepResultEnum.CONTINUE);
    }

    @Test
    void testEqualsAndHashCodeAndCanEqual() {
        PokemonCard att1 = buildPokemonNoAttacks("a1", "A1");
        PokemonCard att2 = buildPokemonNoAttacks("a2", "A2");
        PokemonCard def1 = buildPokemonNoAttacks("d1", "D1");
        PokemonCard def2 = buildPokemonNoAttacks("d2", "D2");
        Attack attk1 = new Attack("M1", 10, Map.of(), null, List.of(), DamageTypeEnum.NORMAL);
        Attack attk2 = new Attack("M2", 20, Map.of(), null, List.of(), DamageTypeEnum.NORMAL);

        AttackContext base = AttackContext.builder()
                .attacker(att1)
                .defender(def1)
                .attack(attk1)
                .gameState(gameState)
                .modifiers(List.of())
                .coinFlips(Map.of("key", CoinResultEnum.HEADS))
                .damage(BigDecimal.valueOf(10))
                .stepResult(StepResultEnum.CONTINUE)
                .headsCount(1)
                .build();

        // same instance
        assertThat(base).isEqualTo(base);
        assertThat(base.hashCode()).isEqualTo(base.hashCode());

        // null and different type
        assertThat(base).isNotEqualTo(null);
        assertThat(base).isNotEqualTo("string");

        // canEqual
        assertThat(base.canEqual(base)).isTrue();
        assertThat(base.canEqual("string")).isFalse();

        // equal values
        AttackContext equalCtx = AttackContext.builder()
                .attacker(att1)
                .defender(def1)
                .attack(attk1)
                .gameState(gameState)
                .modifiers(List.of())
                .coinFlips(Map.of("key", CoinResultEnum.HEADS))
                .damage(BigDecimal.valueOf(10))
                .stepResult(StepResultEnum.CONTINUE)
                .headsCount(1)
                .build();
        assertThat(base).isEqualTo(equalCtx);
        assertThat(base.hashCode()).isEqualTo(equalCtx.hashCode());

        // different attacker
        AttackContext diffAttacker = base.toBuilder().attacker(att2).build();
        assertThat(base).isNotEqualTo(diffAttacker);

        // different defender
        AttackContext diffDefender = base.toBuilder().defender(def2).build();
        assertThat(base).isNotEqualTo(diffDefender);

        // different attack
        AttackContext diffAttack = base.toBuilder().attack(attk2).build();
        assertThat(base).isNotEqualTo(diffAttack);

        // different gameState (null in one)
        AttackContext diffGameState = base.toBuilder().gameState(null).build();
        assertThat(base).isNotEqualTo(diffGameState);

        // different modifiers
        DamageModifier mod = d -> d;
        AttackContext diffModifiers = base.toBuilder().modifiers(List.of(mod)).build();
        assertThat(base).isNotEqualTo(diffModifiers);

        // different coinFlips
        AttackContext diffCoinFlips = base.toBuilder().coinFlips(Map.of()).build();
        assertThat(base).isNotEqualTo(diffCoinFlips);

        // different damage
        AttackContext diffDamage = base.toBuilder().damage(BigDecimal.valueOf(99)).build();
        assertThat(base).isNotEqualTo(diffDamage);

        // different stepResult
        AttackContext diffStepResult = base.toBuilder().stepResult(StepResultEnum.TERMINATE).build();
        assertThat(base).isNotEqualTo(diffStepResult);

        // different headsCount
        AttackContext diffHeads = base.toBuilder().headsCount(2).build();
        assertThat(base).isNotEqualTo(diffHeads);
    }

    @Test
    void testToString() {
        PokemonCard att = buildPokemonNoAttacks("a", "A");
        PokemonCard def = buildPokemonNoAttacks("d", "D");
        Attack attk = new Attack("M", 10, Map.of(), null, List.of(), DamageTypeEnum.NORMAL);
        AttackContext ctx = AttackContext.builder()
                .attacker(att)
                .defender(def)
                .attack(attk)
                .gameState(gameState)
                .damage(BigDecimal.valueOf(15))
                .build();

        String str = ctx.toString();
        assertThat(str).contains("AttackContext");
        assertThat(str).contains("damage=15");
    }
}
