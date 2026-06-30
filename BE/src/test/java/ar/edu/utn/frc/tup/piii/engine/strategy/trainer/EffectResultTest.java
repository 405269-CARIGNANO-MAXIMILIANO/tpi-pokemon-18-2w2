package ar.edu.utn.frc.tup.piii.engine.strategy.trainer;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EffectResultTest {

    @Test
    void ok_noMessage_isSuccessWithEmptyMessage() {
        EffectResult result = EffectResult.ok();
        assertThat(result.success()).isTrue();
        assertThat(result.message()).isEmpty();
        assertThat(result.isFailure()).isFalse();
    }

    @Test
    void ok_withMessage_isSuccessWithGivenMessage() {
        EffectResult result = EffectResult.ok("Effect applied");
        assertThat(result.success()).isTrue();
        assertThat(result.message()).isEqualTo("Effect applied");
        assertThat(result.isFailure()).isFalse();
    }

    @Test
    void failure_isNotSuccessWithGivenMessage() {
        EffectResult result = EffectResult.failure("Not enough cards");
        assertThat(result.success()).isFalse();
        assertThat(result.message()).isEqualTo("Not enough cards");
        assertThat(result.isFailure()).isTrue();
    }

    @Test
    void equalResults_areEqual() {
        EffectResult a = EffectResult.ok("msg");
        EffectResult b = EffectResult.ok("msg");
        assertThat(a).isEqualTo(b);
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
    }

    @Test
    void differentSuccessFlag_notEqual() {
        EffectResult a = EffectResult.ok("msg");
        EffectResult b = EffectResult.failure("msg");
        assertThat(a).isNotEqualTo(b);
    }

    @Test
    void differentMessage_notEqual() {
        EffectResult a = EffectResult.ok("msg1");
        EffectResult b = EffectResult.ok("msg2");
        assertThat(a).isNotEqualTo(b);
    }

    @Test
    void toString_containsSuccessAndMessage() {
        EffectResult result = EffectResult.ok("hello");
        String s = result.toString();
        assertThat(s).contains("true");
        assertThat(s).contains("hello");
    }

    @Test
    void constructorDirectly_setsFields() {
        EffectResult result = new EffectResult(false, "direct");
        assertThat(result.success()).isFalse();
        assertThat(result.message()).isEqualTo("direct");
        assertThat(result.isFailure()).isTrue();
    }
}
