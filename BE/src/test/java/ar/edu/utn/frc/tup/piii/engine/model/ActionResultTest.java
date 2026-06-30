package ar.edu.utn.frc.tup.piii.engine.model;

import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ActionResultTest {

    @Test
    void success_noArgs_isSuccessNoMessage() {
        ActionResult result = ActionResult.success();
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getMessage()).isNull();
        assertThat(result.getNextPhase()).isNull();
        assertThat(result.hasTransition()).isFalse();
        assertThat(result.getExtraLogs()).isEmpty();
    }

    @Test
    void success_withMessage_setsMessage() {
        ActionResult result = ActionResult.success("done");
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getMessage()).isEqualTo("done");
        assertThat(result.hasTransition()).isFalse();
    }

    @Test
    void successWithTransition_phaseOnly_setsPhase() {
        ActionResult result = ActionResult.successWithTransition(TurnPhaseTypeEnum.MAIN);
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getNextPhase()).isEqualTo(TurnPhaseTypeEnum.MAIN);
        assertThat(result.hasTransition()).isTrue();
        assertThat(result.getMessage()).isNull();
    }

    @Test
    void successWithTransition_phaseAndMessage_setsBoth() {
        ActionResult result = ActionResult.successWithTransition(TurnPhaseTypeEnum.DRAW, "phase change");
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getNextPhase()).isEqualTo(TurnPhaseTypeEnum.DRAW);
        assertThat(result.getMessage()).isEqualTo("phase change");
        assertThat(result.hasTransition()).isTrue();
    }

    @Test
    void successWithTransition_phaseMessageAndLogs_setsAll() {
        List<String> logs = List.of("log1", "log2");
        ActionResult result = ActionResult.successWithTransition(TurnPhaseTypeEnum.ATTACK, "attacking", logs);
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getNextPhase()).isEqualTo(TurnPhaseTypeEnum.ATTACK);
        assertThat(result.getMessage()).isEqualTo("attacking");
        assertThat(result.getExtraLogs()).containsExactly("log1", "log2");
    }

    @Test
    void successWithTransition_nullLogs_returnsEmptyList() {
        ActionResult result = ActionResult.successWithTransition(TurnPhaseTypeEnum.MAIN, "msg", null);
        assertThat(result.getExtraLogs()).isEmpty();
    }

    @Test
    void failure_setsMessageAndNotSuccess() {
        ActionResult result = ActionResult.failure("invalid action");
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getMessage()).isEqualTo("invalid action");
        assertThat(result.hasTransition()).isFalse();
        assertThat(result.getNextPhase()).isNull();
    }
}
