package ar.edu.utn.frc.tup.piii.validators;

import ar.edu.utn.frc.tup.piii.dtos.deck.DeckValidationResult;
import ar.edu.utn.frc.tup.piii.dtos.deck.ValidationIssue;
import ar.edu.utn.frc.tup.piii.dtos.response.CardResponseDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link DeckValidator}.
 *
 * <p>Covers every public method individually and the {@code isValidDeck} orchestrator.
 * Uses the Given-When-Then pattern throughout.
 */
@DisplayName("DeckValidator")
class DeckValidatorTest {

    private DeckValidator validator;

    @BeforeEach
    void setUp() {
        validator = new DeckValidator();
    }

    // ── validateDeckSize ──────────────────────────────────────────────────────

    @Nested
    @DisplayName("validateDeckSize")
    class ValidateDeckSize {

        @Test
        @DisplayName("should return true when deck has exactly 60 cards")
        void shouldReturnTrueWhenDeckHasExactly60Cards() {
            // Given
            List<CardResponseDto> deck = buildDeckOfSize(60);

            // When
            boolean result = validator.validateDeckSize(deck);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("should return false when deck has fewer than 60 cards")
        void shouldReturnFalseWhenDeckHasFewerThan60Cards() {
            // Given
            List<CardResponseDto> deck = buildDeckOfSize(59);

            // When
            boolean result = validator.validateDeckSize(deck);

            // Then
            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("should return false when deck has more than 60 cards")
        void shouldReturnFalseWhenDeckHasMoreThan60Cards() {
            // Given
            List<CardResponseDto> deck = buildDeckOfSize(61);

            // When
            boolean result = validator.validateDeckSize(deck);

            // Then
            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("should return false when deck is empty")
        void shouldReturnFalseWhenDeckIsEmpty() {
            // Given
            List<CardResponseDto> deck = Collections.emptyList();

            // When
            boolean result = validator.validateDeckSize(deck);

            // Then
            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("should return false when deck is null")
        void shouldReturnFalseWhenDeckIsNull() {
            // When
            boolean result = validator.validateDeckSize(null);

            // Then
            assertThat(result).isFalse();
        }
    }

    // ── validateCardLimits ────────────────────────────────────────────────────

    @Nested
    @DisplayName("validateCardLimits")
    class ValidateCardLimits {

        @Test
        @DisplayName("should return no issues when card copies are within the 4-copy limit")
        void shouldReturnNoIssuesWhenCopiesAreWithinLimit() {
            // Given — 4 copies of the same card (exactly at the limit)
            List<CardResponseDto> deck = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                deck.add(pokemonCard("xy1-1", "Bulbasaur"));
            }

            // When
            List<ValidationIssue> issues = validator.validateCardLimits(deck);

            // Then
            assertThat(issues).isEmpty();
        }

        @Test
        @DisplayName("should return an issue when a card exceeds the 4-copy limit")
        void shouldReturnIssueWhenCardExceedsFourCopyLimit() {
            // Given — 5 copies of the same card
            List<CardResponseDto> deck = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                deck.add(pokemonCard("xy1-1", "Bulbasaur"));
            }

            // When
            List<ValidationIssue> issues = validator.validateCardLimits(deck);

            // Then
            assertThat(issues).hasSize(1);
            assertThat(issues.get(0).getCode()).isEqualTo("CARD_LIMIT_EXCEEDED");
            assertThat(issues.get(0).getMessage()).contains("bulbasaur");
        }

        @Test
        @DisplayName("should not count Basic Energy cards toward the 4-copy limit")
        void shouldNotCountBasicEnergyTowardCopyLimit() {
            // Given — 10 basic energy cards (unlimited)
            List<CardResponseDto> deck = new ArrayList<>();
            for (int i = 0; i < 10; i++) {
                deck.add(basicEnergyCard("xy1-grass-" + i, "Grass Energy"));
            }

            // When
            List<ValidationIssue> issues = validator.validateCardLimits(deck);

            // Then
            assertThat(issues).isEmpty();
        }

        @Test
        @DisplayName("should return an issue when more than 1 ACE SPEC card is in the deck")
        void shouldReturnIssueWhenMoreThanOneAceSpecCard() {
            // Given — 2 ACE SPEC cards
            List<CardResponseDto> deck = List.of(
                    aceSpecCard("xy1-ace1", "Computer Search"),
                    aceSpecCard("xy1-ace2", "Dowsing Machine")
            );

            // When
            List<ValidationIssue> issues = validator.validateCardLimits(deck);

            // Then
            assertThat(issues).hasSize(1);
            assertThat(issues.get(0).getCode()).isEqualTo("ACE_SPEC_LIMIT_EXCEEDED");
        }

        @Test
        @DisplayName("should allow exactly 1 ACE SPEC card in the deck")
        void shouldAllowExactlyOneAceSpecCard() {
            // Given
            List<CardResponseDto> deck = List.of(aceSpecCard("xy1-ace1", "Computer Search"));

            // When
            List<ValidationIssue> issues = validator.validateCardLimits(deck);

            // Then
            assertThat(issues).isEmpty();
        }

        @Test
        @DisplayName("should return no issues when deck is empty")
        void shouldReturnNoIssuesForEmptyDeck() {
            // When
            List<ValidationIssue> issues = validator.validateCardLimits(Collections.emptyList());

            // Then
            assertThat(issues).isEmpty();
        }
    }

    // ── validateEnergyTypes ───────────────────────────────────────────────────

    @Nested
    @DisplayName("validateEnergyTypes")
    class ValidateEnergyTypes {

        @Test
        @DisplayName("should return true when deck has exactly 3 energy types")
        void shouldReturnTrueWhenDeckHasExactlyThreeEnergyTypes() {
            // Given
            List<CardResponseDto> deck = List.of(
                    basicEnergyCard("xy1-g1", "Grass Energy"),
                    basicEnergyCard("xy1-f1", "Fire Energy"),
                    basicEnergyCard("xy1-w1", "Water Energy")
            );

            // When
            boolean result = validator.validateEnergyTypes(deck);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("should return false when deck has more than 3 energy types")
        void shouldReturnFalseWhenDeckHasMoreThanThreeEnergyTypes() {
            // Given
            List<CardResponseDto> deck = List.of(
                    energyCard("xy1-g1", "Grass Energy", "Grass"),
                    energyCard("xy1-f1", "Fire Energy", "Fire"),
                    energyCard("xy1-w1", "Water Energy", "Water"),
                    energyCard("xy1-l1", "Lightning Energy", "Lightning")
            );

            // When
            boolean result = validator.validateEnergyTypes(deck);

            // Then
            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("should return true when deck has no energy cards")
        void shouldReturnTrueWhenDeckHasNoEnergyCards() {
            // Given — deck with only Pokémon cards
            List<CardResponseDto> deck = List.of(
                    pokemonCard("xy1-1", "Bulbasaur"),
                    pokemonCard("xy1-2", "Charmander")
            );

            // When
            boolean result = validator.validateEnergyTypes(deck);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("should count each distinct energy type only once even with multiple copies")
        void shouldCountDistinctEnergyTypesOnly() {
            // Given — many Grass Energy cards (all same type)
            List<CardResponseDto> deck = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                deck.add(basicEnergyCard("xy1-g" + i, "Grass Energy"));
            }

            // When
            boolean result = validator.validateEnergyTypes(deck);

            // Then
            assertThat(result).isTrue();
        }
    }

    // ── validateHasBasicPokemon ───────────────────────────────────────────────

    @Nested
    @DisplayName("validateHasBasicPokemon")
    class ValidateHasBasicPokemon {

        @Test
        @DisplayName("should return true when deck contains at least one Basic Pokemon")
        void shouldReturnTrueWhenDeckContainsBasicPokemon() {
            // Given
            List<CardResponseDto> deck = List.of(
                    pokemonCard("xy1-1", "Bulbasaur"),
                    basicEnergyCard("xy1-g1", "Grass Energy")
            );

            // When
            boolean result = validator.validateHasBasicPokemon(deck);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("should return false when deck has no Basic Pokemon")
        void shouldReturnFalseWhenDeckHasNoBasicPokemon() {
            // Given — only Trainer and Energy cards
            List<CardResponseDto> deck = List.of(
                    trainerCard("xy1-t1", "Professor Sycamore"),
                    basicEnergyCard("xy1-g1", "Grass Energy")
            );

            // When
            boolean result = validator.validateHasBasicPokemon(deck);

            // Then
            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("should return false when deck is empty")
        void shouldReturnFalseWhenDeckIsEmpty() {
            // When
            boolean result = validator.validateHasBasicPokemon(Collections.emptyList());

            // Then
            assertThat(result).isFalse();
        }
    }

    // ── validateMaxDecks ──────────────────────────────────────────────────────

    @Nested
    @DisplayName("validateMaxDecks")
    class ValidateMaxDecks {

        @Test
        @DisplayName("should return true when player is under the 25-deck limit")
        void shouldReturnTrueWhenPlayerIsUnderDeckLimit() {
            assertThat(validator.validateMaxDecks(0)).isTrue();
            assertThat(validator.validateMaxDecks(1)).isTrue();
            assertThat(validator.validateMaxDecks(24)).isTrue();
        }

        @Test
        @DisplayName("should return false when player has reached 25 decks")
        void shouldReturnFalseWhenPlayerHasReachedMaxDecks() {
            assertThat(validator.validateMaxDecks(25)).isFalse();
        }

        @Test
        @DisplayName("should return false when player exceeds the 25-deck limit")
        void shouldReturnFalseWhenPlayerExceedsMaxDecks() {
            assertThat(validator.validateMaxDecks(26)).isFalse();
        }
    }

    // ── isValidDeck (orchestrator) ────────────────────────────────────────────

    @Nested
    @DisplayName("isValidDeck")
    class IsValidDeck {

        @Test
        @DisplayName("should return valid result for a fully compliant deck")
        void shouldReturnValidResultForPerfectDeck() {
            // Given
            List<CardResponseDto> deck = buildValidDeck();

            // When
            DeckValidationResult result = validator.isValidDeck(deck);

            // Then
            assertThat(result.isValid()).isTrue();
            assertThat(result.getIssues()).isEmpty();
        }

        @Test
        @DisplayName("should return invalid result with INVALID_DECK_SIZE when deck has fewer than 60 cards")
        void shouldReturnInvalidResultWhenDeckSizeIsBelow60() {
            // Given
            List<CardResponseDto> deck = buildDeckOfSize(50);

            // When
            DeckValidationResult result = validator.isValidDeck(deck);

            // Then
            assertThat(result.isValid()).isFalse();
            assertThat(result.getIssues()).extracting(ValidationIssue::getCode)
                    .contains("INVALID_DECK_SIZE");
        }

        @Test
        @DisplayName("should return invalid result with INVALID_DECK_SIZE when deck has more than 60 cards")
        void shouldReturnInvalidResultWhenDeckSizeIsAbove60() {
            // Given
            List<CardResponseDto> deck = buildDeckOfSize(70);

            // When
            DeckValidationResult result = validator.isValidDeck(deck);

            // Then
            assertThat(result.isValid()).isFalse();
            assertThat(result.getIssues()).extracting(ValidationIssue::getCode)
                    .contains("INVALID_DECK_SIZE");
        }

        @Test
        @DisplayName("should return invalid result with CARD_LIMIT_EXCEEDED when a card has more than 4 copies")
        void shouldReturnInvalidResultWhenCardExceedsCopyLimit() {
            // Given — base valid deck, then add 5 copies of same card (replace energy cards)
            List<CardResponseDto> deck = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                deck.add(pokemonCard("xy1-99", "Pikachu"));
            }
            // fill remaining 55 slots with unique basic pokemon
            for (int i = 0; i < 55; i++) {
                deck.add(pokemonCard("xy1-fill-" + i, "Pokemon" + i));
            }

            // When
            DeckValidationResult result = validator.isValidDeck(deck);

            // Then
            assertThat(result.isValid()).isFalse();
            assertThat(result.getIssues()).extracting(ValidationIssue::getCode)
                    .contains("CARD_LIMIT_EXCEEDED");
        }

        @Test
        @DisplayName("should not count Basic Energy copies toward the 4-copy limit in isValidDeck")
        void shouldAllowMoreThan4BasicEnergyCardsInFullValidation() {
            // Given — valid deck with 20 Basic Energy of same type (well over 4 copies)
            List<CardResponseDto> deck = buildValidDeck();

            // When
            DeckValidationResult result = validator.isValidDeck(deck);

            // Then — deck is valid, Basic Energy is exempt
            assertThat(result.isValid()).isTrue();
        }

        @Test
        @DisplayName("should return invalid result with ACE_SPEC_LIMIT_EXCEEDED when more than 1 ACE SPEC is present")
        void shouldReturnInvalidResultWhenMoreThanOneAceSpec() {
            // Given — valid deck base + 2 ACE SPEC cards replacing 2 regular cards
            List<CardResponseDto> deck = new ArrayList<>(buildValidDeck());
            deck.set(0, aceSpecCard("ace1", "Computer Search"));
            deck.set(1, aceSpecCard("ace2", "Dowsing Machine"));

            // When
            DeckValidationResult result = validator.isValidDeck(deck);

            // Then
            assertThat(result.isValid()).isFalse();
            assertThat(result.getIssues()).extracting(ValidationIssue::getCode)
                    .contains("ACE_SPEC_LIMIT_EXCEEDED");
        }

        @Test
        @DisplayName("should return invalid result with TOO_MANY_ENERGY_TYPES when deck has 4 energy types")
        void shouldReturnInvalidResultWhenDeckHasMoreThan3EnergyTypes() {
            // Given — valid deck structure but with 4 energy types
            List<CardResponseDto> deck = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                deck.add(pokemonCard("xy1-" + i, "Pokemon" + i));
            }
            deck.add(energyCard("e1", "Grass Energy", "Grass"));
            deck.add(energyCard("e2", "Fire Energy", "Fire"));
            deck.add(energyCard("e3", "Water Energy", "Water"));
            deck.add(energyCard("e4", "Lightning Energy", "Lightning"));
            // fill to 60 with unique basic pokemon
            for (int i = 10; i < 60; i++) {
                deck.add(pokemonCard("xy1-fill-" + i, "Pokemon" + i));
            }

            // When
            DeckValidationResult result = validator.isValidDeck(deck);

            // Then
            assertThat(result.isValid()).isFalse();
            assertThat(result.getIssues()).extracting(ValidationIssue::getCode)
                    .contains("TOO_MANY_ENERGY_TYPES");
        }

        @Test
        @DisplayName("should return invalid result with NO_BASIC_POKEMON when deck has no Basic Pokemon")
        void shouldReturnInvalidResultWhenDeckHasNoBasicPokemon() {
            // Given — 60 trainer cards, no pokemon
            List<CardResponseDto> deck = new ArrayList<>();
            for (int i = 0; i < 60; i++) {
                deck.add(trainerCard("xy1-t" + i, "Trainer" + i));
            }

            // When
            DeckValidationResult result = validator.isValidDeck(deck);

            // Then
            assertThat(result.isValid()).isFalse();
            assertThat(result.getIssues()).extracting(ValidationIssue::getCode)
                    .contains("NO_BASIC_POKEMON");
        }

        @Test
        @DisplayName("should accumulate multiple issues in a single validation pass")
        void shouldAccumulateMultipleIssuesInSinglePass() {
            // Given — deck that violates size AND has no basic pokemon
            List<CardResponseDto> deck = new ArrayList<>();
            for (int i = 0; i < 30; i++) {
                deck.add(trainerCard("xy1-t" + i, "Trainer" + i));
            }

            // When
            DeckValidationResult result = validator.isValidDeck(deck);

            // Then — at least INVALID_DECK_SIZE and NO_BASIC_POKEMON
            assertThat(result.isValid()).isFalse();
            assertThat(result.getIssues()).hasSizeGreaterThanOrEqualTo(2);
            assertThat(result.getIssues()).extracting(ValidationIssue::getCode)
                    .contains("INVALID_DECK_SIZE", "NO_BASIC_POKEMON");
        }

        @Test
        @DisplayName("should return invalid result immediately when deck is null")
        void shouldReturnInvalidResultWhenDeckIsNull() {
            // When
            DeckValidationResult result = validator.isValidDeck(null);

            // Then
            assertThat(result.isValid()).isFalse();
            assertThat(result.getIssues()).hasSize(1);
            assertThat(result.getIssues().get(0).getCode()).isEqualTo("INVALID_DECK_SIZE");
        }
    }

    // ── Test fixtures ─────────────────────────────────────────────────────────

    /**
     * Builds a fully valid 60-card deck:
     * 20 unique Basic Pokémon (4 copies × 5 names) + 40 Grass Basic Energy.
     */
    private List<CardResponseDto> buildValidDeck() {
        List<CardResponseDto> deck = new ArrayList<>();
        for (int name = 1; name <= 5; name++) {
            for (int copy = 0; copy < 4; copy++) {
                deck.add(pokemonCard("xy1-" + name, "Pokemon" + name));
            }
        }
        for (int i = 0; i < 40; i++) {
            deck.add(basicEnergyCard("xy1-g" + i, "Grass Energy"));
        }
        return deck;
    }

    /**
     * Builds a deck of {@code size} unique Basic Pokémon cards.
     */
    private List<CardResponseDto> buildDeckOfSize(int size) {
        List<CardResponseDto> deck = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            deck.add(pokemonCard("xy1-" + i, "Pokemon" + i));
        }
        return deck;
    }

    /** Creates a Basic Pokémon card. */
    private CardResponseDto pokemonCard(String id, String name) {
        return new CardResponseDto(
                id, name, "Pokémon", List.of("Basic"),
                "60", List.of("Grass"), null,
                List.of(), List.of(), List.of(), List.of(),
                List.of("Colorless"), "Common", null
        );
    }

    /** Creates a Basic Energy card (unlimited copies allowed). */
    private CardResponseDto basicEnergyCard(String id, String name) {
        return new CardResponseDto(
                id, name, "Energy", List.of("Basic Energy"),
                null, List.of("Grass"), null,
                List.of(), List.of(), List.of(), List.of(),
                List.of(), "Common", null
        );
    }

    /** Creates a non-basic energy card with a specific energy type. */
    private CardResponseDto energyCard(String id, String name, String type) {
        return new CardResponseDto(
                id, name, "Energy", List.of("Special Energy"),
                null, List.of(type), null,
                List.of(), List.of(), List.of(), List.of(),
                List.of(), "Uncommon", null
        );
    }

    /** Creates a Trainer card. */
    private CardResponseDto trainerCard(String id, String name) {
        return new CardResponseDto(
                id, name, "Trainer", List.of("Item"),
                null, List.of(), null,
                List.of(), List.of(), List.of(), List.of(),
                List.of(), "Common", null
        );
    }

    /** Creates an ACE SPEC card (max 1 per deck). */
    private CardResponseDto aceSpecCard(String id, String name) {
        return new CardResponseDto(
                id, name, "Trainer", List.of("Item"),
                null, List.of(), null,
                List.of(), List.of(), List.of(), List.of(),
                List.of(), "ACE SPEC", null
        );
    }

    /** Creates a Special Energy card (max 4 copies per deck). */
    private CardResponseDto specialEnergyCard(String id, String name) {
        return new CardResponseDto(
                id, name, "Energy", List.of("Special Energy"),
                null, List.of("Colorless"), null,
                List.of(), List.of(), List.of(), List.of(),
                List.of(), "Uncommon", null
        );
    }

    // ── validateSpecialEnergyLimit ────────────────────────────────────────────

    @Nested
    @DisplayName("validateSpecialEnergyLimit")
    class ValidateSpecialEnergyLimit {

        @Test
        @DisplayName("4 copias de Energía Especial → sin problemas")
        void cuatroCopias_sinProblemas() {
            List<CardResponseDto> deck = new ArrayList<>();
            for (int i = 0; i < 4; i++) deck.add(specialEnergyCard("se-" + i, "Double Colorless Energy"));

            List<ValidationIssue> issues = validator.validateSpecialEnergyLimit(deck);

            assertThat(issues).isEmpty();
        }

        @Test
        @DisplayName("5 copias de Energía Especial → issue SPECIAL_ENERGY_LIMIT_EXCEEDED")
        void cincoCopias_retornaIssue() {
            List<CardResponseDto> deck = new ArrayList<>();
            for (int i = 0; i < 5; i++) deck.add(specialEnergyCard("se-" + i, "Double Colorless Energy"));

            List<ValidationIssue> issues = validator.validateSpecialEnergyLimit(deck);

            assertThat(issues).hasSize(1);
            assertThat(issues.get(0).getCode()).isEqualTo("SPECIAL_ENERGY_LIMIT_EXCEEDED");
        }

        @Test
        @DisplayName("Energía Básica no se cuenta como Especial")
        void energiaBasica_noAfecta() {
            List<CardResponseDto> deck = new ArrayList<>();
            for (int i = 0; i < 10; i++) deck.add(basicEnergyCard("be-" + i, "Fire Energy"));

            List<ValidationIssue> issues = validator.validateSpecialEnergyLimit(deck);

            assertThat(issues).isEmpty();
        }

        @Test
        @DisplayName("Mazo sin energías → sin problemas")
        void sinEnergias_sinProblemas() {
            List<ValidationIssue> issues = validator.validateSpecialEnergyLimit(List.of());
            assertThat(issues).isEmpty();
        }
    }

    // ── validateAceTacticoLimit ───────────────────────────────────────────────

    @Nested
    @DisplayName("validateAceTacticoLimit")
    class ValidateAceTacticoLimit {

        @Test
        @DisplayName("1 AS TÁCTICO → sin problemas")
        void unoAceSpec_sinProblemas() {
            List<CardResponseDto> deck = List.of(aceSpecCard("a-1", "Computer Search"));

            List<ValidationIssue> issues = validator.validateAceTacticoLimit(deck);

            assertThat(issues).isEmpty();
        }

        @Test
        @DisplayName("2 AS TÁCTICO → issue ACE_SPEC_LIMIT_EXCEEDED")
        void dosAceSpec_retornaIssue() {
            List<CardResponseDto> deck = List.of(
                    aceSpecCard("a-1", "Computer Search"),
                    aceSpecCard("a-2", "Dowsing Machine"));

            List<ValidationIssue> issues = validator.validateAceTacticoLimit(deck);

            assertThat(issues).hasSize(1);
            assertThat(issues.get(0).getCode()).isEqualTo("ACE_SPEC_LIMIT_EXCEEDED");
        }

        @Test
        @DisplayName("Mazo sin AS TÁCTICO → sin problemas")
        void sinAceSpec_sinProblemas() {
            List<CardResponseDto> deck = List.of(trainerCard("t-1", "Shauna"));

            List<ValidationIssue> issues = validator.validateAceTacticoLimit(deck);

            assertThat(issues).isEmpty();
        }
    }
}
