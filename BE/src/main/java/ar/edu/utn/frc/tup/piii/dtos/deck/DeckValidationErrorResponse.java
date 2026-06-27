package ar.edu.utn.frc.tup.piii.dtos.deck;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * Error response body returned when a deck fails validation (HTTP 422).
 * Extends the standard error structure with the full list of rule violations.
 */
@Data
@Builder
public class DeckValidationErrorResponse {

    private String timestamp;
    private int status;
    private String error;
    private String message;
    private List<ValidationIssue> issues;
}
