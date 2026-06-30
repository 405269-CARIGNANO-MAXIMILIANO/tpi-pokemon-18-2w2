package ar.edu.utn.frc.tup.piii.engine.chain;

import ar.edu.utn.frc.tup.piii.engine.chain.handlers.ConfusionCheckHandler;
import ar.edu.utn.frc.tup.piii.engine.chain.handlers.DamageApplicationHandler;
import ar.edu.utn.frc.tup.piii.engine.chain.handlers.EnergyValidationHandler;
import ar.edu.utn.frc.tup.piii.engine.chain.handlers.ModifierHandler;
import ar.edu.utn.frc.tup.piii.engine.chain.handlers.PostDamageStep;
import ar.edu.utn.frc.tup.piii.engine.chain.handlers.PreAttackHandler;
import ar.edu.utn.frc.tup.piii.engine.chain.handlers.SelectionHandler;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.engine.observer.GameEventPublisherInterface;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.DamageTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.StepResultEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AttackPipelineTest {

    @Mock EnergyValidationHandler validationStep;
    @Mock ConfusionCheckHandler confusionStep;
    @Mock SelectionHandler targetingStep;
    @Mock PreAttackHandler coinFlipStep;
    @Mock ModifierHandler externalEffectsStep;
    @Mock DamageApplicationHandler damageCalculationStep;
    @Mock PostDamageStep postAttackStep;
    @Mock GameEventPublisherInterface eventPublisher;
    @Mock GameState gameState;

    private AttackPipeline pipeline;

    @BeforeEach
    void setUp() {
        pipeline = new AttackPipeline(
                validationStep, confusionStep, targetingStep,
                coinFlipStep, externalEffectsStep, damageCalculationStep,
                postAttackStep, eventPublisher
        );
    }

    private PokemonCard buildPokemon(String id, String name) {
        return new PokemonCard(id, name, CardTypeEnum.FIRE, List.of(), false,
                60, List.of(), null, null, PokemonStage.BASIC);
    }

    private Attack buildAttack() {
        return new Attack("Ember", 30, Map.of(), null, List.of(), DamageTypeEnum.NORMAL);
    }

    private AttackContext buildValidContext() {
        return AttackContext.builder()
                .attacker(buildPokemon("a1", "Charmander"))
                .defender(buildPokemon("d1", "Squirtle"))
                .attack(buildAttack())
                .gameState(gameState)
                .build();
    }

    @Test
    void validatePreconditions_nullContext_returnsFalse() {
        assertThat(pipeline.validatePreconditions(null)).isFalse();
    }

    @Test
    void validatePreconditions_nullAttacker_returnsFalse() {
        AttackContext ctx = AttackContext.builder()
                .defender(buildPokemon("d1", "Squirtle"))
                .attack(buildAttack())
                .gameState(gameState)
                .build();
        assertThat(pipeline.validatePreconditions(ctx)).isFalse();
    }

    @Test
    void validatePreconditions_nullAttack_returnsFalse() {
        AttackContext ctx = AttackContext.builder()
                .attacker(buildPokemon("a1", "Charmander"))
                .defender(buildPokemon("d1", "Squirtle"))
                .gameState(gameState)
                .build();
        assertThat(pipeline.validatePreconditions(ctx)).isFalse();
    }

    @Test
    void validatePreconditions_nullGameState_returnsFalse() {
        AttackContext ctx = AttackContext.builder()
                .attacker(buildPokemon("a1", "Charmander"))
                .attack(buildAttack())
                .build();
        assertThat(pipeline.validatePreconditions(ctx)).isFalse();
    }

    @Test
    void validatePreconditions_allPresent_returnsTrue() {
        assertThat(pipeline.validatePreconditions(buildValidContext())).isTrue();
    }

    @Test
    void executeAttack_nullContext_throwsPipelineException() {
        assertThatThrownBy(() -> pipeline.executeAttack(null))
                .isInstanceOf(AttackPipelineException.class);
    }

    @Test
    void executeAttack_invalidPreconditions_throwsPipelineException() {
        AttackContext ctx = AttackContext.builder()
                .attacker(buildPokemon("a1", "Charmander"))
                .build(); // missing attack and gameState

        assertThatThrownBy(() -> pipeline.executeAttack(ctx))
                .isInstanceOf(AttackPipelineException.class);
    }

    @Test
    void executeAttack_fullPipeline_success() {
        AttackContext ctx = buildValidContext();
        AttackContext terminated = ctx.withStepResult(StepResultEnum.TERMINATE);

        when(validationStep.handle(any())).thenReturn(ctx);
        when(confusionStep.handle(any())).thenReturn(ctx);
        when(targetingStep.handle(any())).thenReturn(ctx);
        when(coinFlipStep.handle(any())).thenReturn(ctx);
        when(externalEffectsStep.handle(any())).thenReturn(ctx);
        when(damageCalculationStep.handle(any())).thenReturn(ctx);
        when(postAttackStep.execute(any())).thenReturn(terminated);

        AttackContext result = pipeline.executeAttack(ctx);

        assertThat(result).isNotNull();
    }
}
