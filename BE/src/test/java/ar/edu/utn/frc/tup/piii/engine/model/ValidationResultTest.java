package ar.edu.utn.frc.tup.piii.engine.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ValidationResultTest {

    @Test
    void ok_isValid_true() {
        ValidationResult result = ValidationResult.ok();
        assertThat(result.isValid()).isTrue();
        assertThat(result.isInvalid()).isFalse();
        assertThat(result.getErrorMessage()).isNull();
    }

    @Test
    void error_isValid_false_andContainsMessage() {
        ValidationResult result = ValidationResult.error("bad input");
        assertThat(result.isValid()).isFalse();
        assertThat(result.isInvalid()).isTrue();
        assertThat(result.getErrorMessage()).isEqualTo("bad input");
    }

    @Test
    void builder_canBuildExplicitly() {
        ValidationResult result = ValidationResult.builder()
                .valid(true)
                .errorMessage("irrelevant")
                .build();
        assertThat(result.isValid()).isTrue();
        assertThat(result.getErrorMessage()).isEqualTo("irrelevant");
    }

    @Test
    void error_differentMessages_areDistinct() {
        ValidationResult r1 = ValidationResult.error("msg1");
        ValidationResult r2 = ValidationResult.error("msg2");
        assertThat(r1.getErrorMessage()).isNotEqualTo(r2.getErrorMessage());
    }

    @Test
    void testLombokBoilerplate() {
        ValidationResult r1 = new ValidationResult(true, "message");
        ValidationResult r2 = new ValidationResult(true, "message");
        ValidationResult rDifferentValid = new ValidationResult(false, "message");
        ValidationResult rDifferentMsg = new ValidationResult(true, "other message");
        ValidationResult rNullMsg = new ValidationResult(true, null);

        // equals same object
        assertThat(r1.equals(r1)).isTrue();
        // equals null
        assertThat(r1.equals(null)).isFalse();
        // equals different class
        assertThat(r1.equals("not a result")).isFalse();
        // equals same values
        assertThat(r1.equals(r2)).isTrue();
        // equals different valid
        assertThat(r1.equals(rDifferentValid)).isFalse();
        // equals different msg
        assertThat(r1.equals(rDifferentMsg)).isFalse();
        // equals null msg
        assertThat(r1.equals(rNullMsg)).isFalse();
        assertThat(rNullMsg.equals(r1)).isFalse();
        assertThat(rNullMsg.equals(new ValidationResult(true, null))).isTrue();

        // hashCode consistency
        assertThat(r1.hashCode()).isEqualTo(r2.hashCode());
        assertThat(r1.hashCode()).isNotEqualTo(rDifferentValid.hashCode());
        assertThat(rNullMsg.hashCode()).isNotNull();

        // toString
        String toStringResult = r1.toString();
        assertThat(toStringResult).contains("valid=true");
        assertThat(toStringResult).contains("errorMessage=message");
        
        // Builder toString
        String builderToString = ValidationResult.builder().toString();
        assertThat(builderToString).isNotNull();
    }
}

