package ar.edu.utn.frc.tup.piii.exception;

import ar.edu.utn.frc.tup.piii.dtos.deck.ValidationIssue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Custom exceptions")
class ExceptionsTest {

    // ── PackNotFoundException ─────────────────────────────────────────────────

    @Test
    @DisplayName("PackNotFoundException: message contains packId and playerId")
    void packNotFoundException() {
        UUID packId = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID playerId = UUID.fromString("00000000-0000-0000-0000-000000000002");
        PackNotFoundException ex = new PackNotFoundException(packId, playerId);

        assertThat(ex).isInstanceOf(RuntimeException.class);
        assertThat(ex.getMessage()).contains(packId.toString()).contains(playerId.toString());
    }

    // ── FreePackNotAvailableException ─────────────────────────────────────────

    @Test
    @DisplayName("FreePackNotAvailableException: message contains minutesRemaining")
    void freePackNotAvailableException() {
        FreePackNotAvailableException ex = new FreePackNotAvailableException(42L);

        assertThat(ex).isInstanceOf(RuntimeException.class);
        assertThat(ex.getMessage()).contains("42");
    }

    @Test
    @DisplayName("FreePackNotAvailableException: zero minutes remaining")
    void freePackNotAvailableExceptionZeroMinutes() {
        FreePackNotAvailableException ex = new FreePackNotAvailableException(0L);
        assertThat(ex.getMessage()).contains("0");
    }

    // ── InsufficientCreditsException ──────────────────────────────────────────

    @Test
    @DisplayName("InsufficientCreditsException: message contains required and available")
    void insufficientCreditsException() {
        InsufficientCreditsException ex = new InsufficientCreditsException(100, 30);

        assertThat(ex).isInstanceOf(RuntimeException.class);
        assertThat(ex.getMessage()).contains("100").contains("30");
    }

    // ── CardNotFoundException ─────────────────────────────────────────────────

    @Test
    @DisplayName("CardNotFoundException: message contains cardId")
    void cardNotFoundException() {
        CardNotFoundException ex = new CardNotFoundException("xy1-6");

        assertThat(ex).isInstanceOf(RuntimeException.class);
        assertThat(ex.getMessage()).contains("xy1-6");
    }

    // ── DeckNotFoundException ─────────────────────────────────────────────────

    @Test
    @DisplayName("DeckNotFoundException: message contains deckId and playerId")
    void deckNotFoundException() {
        UUID deckId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        UUID playerId = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
        DeckNotFoundException ex = new DeckNotFoundException(deckId, playerId);

        assertThat(ex).isInstanceOf(RuntimeException.class);
        assertThat(ex.getMessage()).contains(deckId.toString()).contains(playerId.toString());
    }

    // ── DeckNameAlreadyExistsException ────────────────────────────────────────

    @Test
    @DisplayName("DeckNameAlreadyExistsException: message contains deck name")
    void deckNameAlreadyExistsException() {
        DeckNameAlreadyExistsException ex = new DeckNameAlreadyExistsException("My Deck");

        assertThat(ex).isInstanceOf(RuntimeException.class);
        assertThat(ex.getMessage()).contains("My Deck");
    }

    // ── MaxDecksReachedException ──────────────────────────────────────────────

    @Test
    @DisplayName("MaxDecksReachedException: message contains limit info")
    void maxDecksReachedException() {
        MaxDecksReachedException ex = new MaxDecksReachedException();

        assertThat(ex).isInstanceOf(RuntimeException.class);
        assertThat(ex.getMessage()).contains("25");
    }

    // ── NotYourTurnException ──────────────────────────────────────────────────

    @Test
    @DisplayName("NotYourTurnException: message is propagated")
    void notYourTurnException() {
        NotYourTurnException ex = new NotYourTurnException("Not your turn, player!");

        assertThat(ex).isInstanceOf(RuntimeException.class);
        assertThat(ex.getMessage()).isEqualTo("Not your turn, player!");
    }

    // ── InvalidDeckException ──────────────────────────────────────────────────

    @Test
    @DisplayName("InvalidDeckException: message is 'Deck validation failed' and getIssues() returns issues")
    void invalidDeckException() {
        List<ValidationIssue> issues = List.of(
                ValidationIssue.builder().code("INVALID_DECK_SIZE").message("Must have 60 cards").build(),
                ValidationIssue.builder().code("NO_BASIC_POKEMON").message("Need a basic").build()
        );
        InvalidDeckException ex = new InvalidDeckException(issues);

        assertThat(ex).isInstanceOf(RuntimeException.class);
        assertThat(ex.getMessage()).isEqualTo("Deck validation failed");
        assertThat(ex.getIssues()).hasSize(2);
        assertThat(ex.getIssues().get(0).getCode()).isEqualTo("INVALID_DECK_SIZE");
        assertThat(ex.getIssues().get(1).getCode()).isEqualTo("NO_BASIC_POKEMON");
    }

    @Test
    @DisplayName("InvalidDeckException: empty issue list")
    void invalidDeckExceptionEmptyIssues() {
        InvalidDeckException ex = new InvalidDeckException(List.of());
        assertThat(ex.getIssues()).isEmpty();
    }
}
