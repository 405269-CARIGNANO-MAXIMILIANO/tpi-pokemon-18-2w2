package ar.edu.utn.frc.tup.piii.engine.chain;

import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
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

@ExtendWith(MockitoExtension.class)
class BaseAttackStepTest {

    @Mock
    GameState gameState;

    // Concrete test implementation
    private static class SimpleStep extends BaseAttackStep {
        private boolean shouldExec = true;
        private RuntimeException toThrow = null;
        private AttackStepException stepExToThrow = null;

        @Override
        public boolean shouldExecute(AttackContext context) {
            return shouldExec;
        }

        @Override
        protected AttackContext doExecute(AttackContext context) {
            if (stepExToThrow != null) throw stepExToThrow;
            if (toThrow != null) throw toThrow;
            return context;
        }

        @Override
        public String getStepName() {
            return "TEST_STEP";
        }
    }

    private SimpleStep step;

    @BeforeEach
    void setUp() {
        step = new SimpleStep();
    }

    private PokemonCard buildPokemon(String name) {
        return new PokemonCard("id-" + name, name, CardTypeEnum.FIRE, List.of(), false,
                60, List.of(), null, null, PokemonStage.BASIC);
    }

    private Attack buildAttack() {
        return new Attack("Tackle", 20, Map.of(), null, List.of(), DamageTypeEnum.NORMAL);
    }

    private AttackContext buildContext() {
        return AttackContext.builder()
                .attacker(buildPokemon("Charmander"))
                .defender(buildPokemon("Squirtle"))
                .attack(buildAttack())
                .gameState(gameState)
                .build();
    }

    @Test
    void execute_nullContext_throwsAttackStepException() {
        assertThatThrownBy(() -> step.execute(null))
                .isInstanceOf(AttackStepException.class)
                .hasMessageContaining("AttackContext must not be null");
    }

    @Test
    void execute_nonContinueResult_skipsStep() {
        AttackContext ctx = buildContext().withStepResult(StepResultEnum.TERMINATE);
        AttackContext result = step.execute(ctx);
        assertThat(result.getStepResult()).isEqualTo(StepResultEnum.TERMINATE);
    }

    @Test
    void execute_shouldExecuteFalse_returnsTerminate() {
        step.shouldExec = false;
        AttackContext ctx = buildContext();
        AttackContext result = step.execute(ctx);
        assertThat(result.getStepResult()).isEqualTo(StepResultEnum.TERMINATE);
    }

    @Test
    void execute_shouldExecuteTrue_executesAndReturns() {
        AttackContext ctx = buildContext();
        AttackContext result = step.execute(ctx);
        assertThat(result).isNotNull();
        assertThat(result.getStepResult()).isEqualTo(StepResultEnum.CONTINUE);
    }

    @Test
    void execute_withNext_chainsToNext() {
        SimpleStep nextStep = new SimpleStep();
        step.setNext(nextStep);
        AttackContext ctx = buildContext();
        AttackContext result = step.execute(ctx);
        assertThat(result).isNotNull();
    }

    @Test
    void execute_doExecuteThrowsAttackStepException_propagates() {
        step.stepExToThrow = new AttackStepException("step error");
        AttackContext ctx = buildContext();
        assertThatThrownBy(() -> step.execute(ctx))
                .isInstanceOf(AttackStepException.class)
                .hasMessage("step error");
    }

    @Test
    void execute_doExecuteThrowsGenericException_wrapsInAttackStepException() {
        step.toThrow = new RuntimeException("unexpected");
        AttackContext ctx = buildContext();
        assertThatThrownBy(() -> step.execute(ctx))
                .isInstanceOf(AttackStepException.class)
                .hasMessageContaining("Unexpected error");
    }

    @Test
    void setNext_andGetNext_work() {
        SimpleStep next = new SimpleStep();
        step.setNext(next);
        assertThat(step.getNext()).isEqualTo(next);
    }

    @Test
    void getNext_byDefault_returnsNull() {
        assertThat(step.getNext()).isNull();
    }

    @Test
    void execute_resultTerminate_doesNotChain() {
        // doExecute returns TERMINATE — next should NOT be called
        SimpleStep stepThatTerminates = new SimpleStep() {
            @Override
            protected AttackContext doExecute(AttackContext context) {
                return context.withStepResult(StepResultEnum.TERMINATE);
            }
        };
        SimpleStep nextStep = new SimpleStep();
        stepThatTerminates.setNext(nextStep);

        AttackContext ctx = buildContext();
        AttackContext result = stepThatTerminates.execute(ctx);
        assertThat(result.getStepResult()).isEqualTo(StepResultEnum.TERMINATE);
    }
}
