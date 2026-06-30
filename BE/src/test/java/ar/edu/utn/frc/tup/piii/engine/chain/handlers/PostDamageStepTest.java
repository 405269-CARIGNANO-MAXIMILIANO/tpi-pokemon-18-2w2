package ar.edu.utn.frc.tup.piii.engine.chain.handlers;

import ar.edu.utn.frc.tup.piii.engine.ExclusiveStatusHandler;
import ar.edu.utn.frc.tup.piii.engine.KnockoutProcessor;
import ar.edu.utn.frc.tup.piii.engine.StackableStatusHandler;
import ar.edu.utn.frc.tup.piii.engine.chain.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.DamageTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.StatusEffectEnum;
import ar.edu.utn.frc.tup.piii.enums.StepResultEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PostDamageStepTest {

    @Mock ExclusiveStatusHandler exclusiveStatusHandler;
    @Mock StackableStatusHandler stackableStatusHandler;
    @Mock KnockoutProcessor knockoutProcessor;
    @Mock GameState gameState;

    private PostDamageStep step;

    @BeforeEach
    void setUp() {
        step = new PostDamageStep(exclusiveStatusHandler, stackableStatusHandler, knockoutProcessor);
    }

    private PokemonCard buildPokemon(String id, String name) {
        return new PokemonCard(id, name, CardTypeEnum.FIRE, List.of(), false,
                60, List.of(), null, null, PokemonStage.BASIC);
    }

    private Attack buildAttack(List<StatusEffectEnum> effects, DamageTypeEnum damageType, int baseDmg) {
        return new Attack("Move", baseDmg, Map.of(), null, effects, damageType);
    }

    @Test
    void shouldExecute_alwaysTrue() {
        AttackContext ctx = AttackContext.builder()
                .attacker(buildPokemon("a", "A"))
                .defender(buildPokemon("d", "D"))
                .attack(buildAttack(List.of(), DamageTypeEnum.NORMAL, 0))
                .gameState(gameState)
                .build();
        assertThat(step.shouldExecute(ctx)).isTrue();
    }

    @Test
    void getStepName_returnsPostDamage() {
        assertThat(step.getStepName()).isEqualTo("POST_DAMAGE");
    }

    @Test
    void execute_noStatusEffects_noRecoil_noKO_returnsTerminate() {
        PokemonCard attacker = buildPokemon("a", "Charmander");
        PokemonCard defender = buildPokemon("d", "Squirtle");
        Attack attack = buildAttack(List.of(), DamageTypeEnum.NORMAL, 30);

        AttackContext ctx = AttackContext.builder()
                .attacker(attacker)
                .defender(defender)
                .attack(attack)
                .gameState(gameState)
                .build();

        when(knockoutProcessor.isKnockedOut(defender)).thenReturn(false);
        when(knockoutProcessor.isKnockedOut(attacker)).thenReturn(false);

        AttackContext result = step.execute(ctx);
        assertThat(result.getStepResult()).isEqualTo(StepResultEnum.TERMINATE);
    }

    @Test
    void execute_withNoneStatusEffect_skipsApplication() {
        PokemonCard attacker = buildPokemon("a", "Charmander");
        PokemonCard defender = buildPokemon("d", "Squirtle");
        Attack attack = buildAttack(List.of(StatusEffectEnum.NONE), DamageTypeEnum.NORMAL, 30);

        AttackContext ctx = AttackContext.builder()
                .attacker(attacker)
                .defender(defender)
                .attack(attack)
                .gameState(gameState)
                .build();

        when(knockoutProcessor.isKnockedOut(any())).thenReturn(false);

        step.execute(ctx);
        verify(stackableStatusHandler, never()).applyStackableEffect(any(), any());
        verify(exclusiveStatusHandler, never()).applyExclusiveStatus(any(), any());
    }

    @Test
    void execute_withStackableStatus_appliesIt() {
        PokemonCard attacker = buildPokemon("a", "Charmander");
        PokemonCard defender = buildPokemon("d", "Squirtle");
        Attack attack = buildAttack(List.of(StatusEffectEnum.BURNED), DamageTypeEnum.NORMAL, 30);

        AttackContext ctx = AttackContext.builder()
                .attacker(attacker)
                .defender(defender)
                .attack(attack)
                .gameState(gameState)
                .build();

        when(stackableStatusHandler.canStackWith(StatusEffectEnum.NONE, StatusEffectEnum.BURNED)).thenReturn(true);
        when(stackableStatusHandler.applyStackableEffect(defender, StatusEffectEnum.BURNED)).thenReturn(true);
        when(knockoutProcessor.isKnockedOut(any())).thenReturn(false);

        step.execute(ctx);
        verify(stackableStatusHandler).applyStackableEffect(defender, StatusEffectEnum.BURNED);
    }

    @Test
    void execute_withExclusiveStatus_appliesIt() {
        PokemonCard attacker = buildPokemon("a", "Charmander");
        PokemonCard defender = buildPokemon("d", "Squirtle");
        Attack attack = buildAttack(List.of(StatusEffectEnum.PARALYZED), DamageTypeEnum.NORMAL, 30);

        AttackContext ctx = AttackContext.builder()
                .attacker(attacker)
                .defender(defender)
                .attack(attack)
                .gameState(gameState)
                .build();

        when(stackableStatusHandler.canStackWith(StatusEffectEnum.NONE, StatusEffectEnum.PARALYZED)).thenReturn(false);
        when(exclusiveStatusHandler.isExclusive(StatusEffectEnum.PARALYZED)).thenReturn(true);
        when(exclusiveStatusHandler.applyExclusiveStatus(defender, StatusEffectEnum.PARALYZED)).thenReturn(true);
        when(knockoutProcessor.isKnockedOut(any())).thenReturn(false);

        step.execute(ctx);
        verify(exclusiveStatusHandler).applyExclusiveStatus(defender, StatusEffectEnum.PARALYZED);
    }

    @Test
    void execute_withUnknownStatus_logsWarning() {
        PokemonCard attacker = buildPokemon("a", "Charmander");
        PokemonCard defender = buildPokemon("d", "Squirtle");
        // CONFUSED is neither stackable nor exclusive in this mock
        Attack attack = buildAttack(List.of(StatusEffectEnum.CONFUSED), DamageTypeEnum.NORMAL, 30);

        AttackContext ctx = AttackContext.builder()
                .attacker(attacker)
                .defender(defender)
                .attack(attack)
                .gameState(gameState)
                .build();

        when(stackableStatusHandler.canStackWith(StatusEffectEnum.NONE, StatusEffectEnum.CONFUSED)).thenReturn(false);
        when(exclusiveStatusHandler.isExclusive(StatusEffectEnum.CONFUSED)).thenReturn(false);
        when(knockoutProcessor.isKnockedOut(any())).thenReturn(false);

        step.execute(ctx); // should not throw
        verify(exclusiveStatusHandler, never()).applyExclusiveStatus(any(), any());
    }

    @Test
    void execute_recoilAttack_addsAttackerCounters() {
        PokemonCard attacker = buildPokemon("a", "Charmander");
        PokemonCard defender = buildPokemon("d", "Squirtle");
        Attack attack = buildAttack(List.of(), DamageTypeEnum.RECOIL, 20);

        AttackContext ctx = AttackContext.builder()
                .attacker(attacker)
                .defender(defender)
                .attack(attack)
                .gameState(gameState)
                .build();

        when(knockoutProcessor.isKnockedOut(any())).thenReturn(false);

        step.execute(ctx);
        assertThat(attacker.getDamageCounters()).isEqualTo(2); // 20/10 = 2
    }

    @Test
    void execute_recoilAttackZero_noCounters() {
        PokemonCard attacker = buildPokemon("a", "Charmander");
        PokemonCard defender = buildPokemon("d", "Squirtle");
        Attack attack = buildAttack(List.of(), DamageTypeEnum.RECOIL, 0);

        AttackContext ctx = AttackContext.builder()
                .attacker(attacker)
                .defender(defender)
                .attack(attack)
                .gameState(gameState)
                .build();

        when(knockoutProcessor.isKnockedOut(any())).thenReturn(false);

        step.execute(ctx);
        assertThat(attacker.getDamageCounters()).isEqualTo(0);
    }

    @Test
    void execute_defenderKO_discardsAndRemoves() {
        PokemonCard attacker = buildPokemon("a", "Charmander");
        PokemonCard defender = buildPokemon("d", "Squirtle");
        Attack attack = buildAttack(List.of(), DamageTypeEnum.NORMAL, 60);

        AttackContext ctx = AttackContext.builder()
                .attacker(attacker)
                .defender(defender)
                .attack(attack)
                .gameState(gameState)
                .build();

        when(knockoutProcessor.isKnockedOut(defender)).thenReturn(true);
        when(knockoutProcessor.isKnockedOut(attacker)).thenReturn(false);

        step.execute(ctx);
        verify(knockoutProcessor).discardAttachedCards(defender, gameState);
        verify(gameState).discardCard(defender);
    }

    @Test
    void execute_attackerKO_discardsAndRemoves() {
        PokemonCard attacker = buildPokemon("a", "Charmander");
        PokemonCard defender = buildPokemon("d", "Squirtle");
        Attack attack = buildAttack(List.of(), DamageTypeEnum.RECOIL, 600);

        AttackContext ctx = AttackContext.builder()
                .attacker(attacker)
                .defender(defender)
                .attack(attack)
                .gameState(gameState)
                .build();

        when(knockoutProcessor.isKnockedOut(defender)).thenReturn(false);
        when(knockoutProcessor.isKnockedOut(attacker)).thenReturn(true);

        step.execute(ctx);
        verify(knockoutProcessor).discardAttachedCards(attacker, gameState);
        verify(gameState).discardCard(attacker);
    }
}
