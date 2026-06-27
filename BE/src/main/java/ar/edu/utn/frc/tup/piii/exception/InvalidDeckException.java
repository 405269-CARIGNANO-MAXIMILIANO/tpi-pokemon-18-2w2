package ar.edu.utn.frc.tup.piii.exception;

import ar.edu.utn.frc.tup.piii.dtos.deck.ValidationIssue;

import java.util.List;

/**
 * Thrown when a player attempts to save a deck that fails one or more validation rules.
 */
public class InvalidDeckException extends RuntimeException {

    private final List<ValidationIssue> issues;

    public InvalidDeckException(List<ValidationIssue> issues) {
        super("Deck validation failed");
        this.issues = issues;
    }

    public List<ValidationIssue> getIssues() {
        return issues;
    }
}
