package ar.edu.utn.frc.tup.piii.engine.model;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class ValidationResult {

    boolean valid;
    String errorMessage;

    public static ValidationResult ok() {
        return builder().valid(true).build();
    }

    public static ValidationResult error(String message) {
        return builder().valid(false).errorMessage(message).build();
    }

    public boolean isInvalid() {
        return !valid;
    }
}
