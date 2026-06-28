package ar.edu.utn.frc.tup.piii.validators;

import ar.edu.utn.frc.tup.piii.dtos.deck.DeckValidationResult;
import ar.edu.utn.frc.tup.piii.dtos.deck.ValidationIssue;
import ar.edu.utn.frc.tup.piii.dtos.response.CardResponseDto;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Validates a deck of Pokémon TCG cards against the official XY format rules.
 *
 * <p>This component is specific to the <em>Deck Builder</em> flow and must not
 * be confused with {@code RuleValidator}, which validates in-game actions
 * (attacks, retreats, evolutions) during an active match.
 *
 * <p>All validation methods are intentionally stateless so that this bean can
 * be shared freely across service calls without thread-safety concerns.
 *
 * <p>Rule summary:
 * <ul>
 *   <li>Exactly 60 cards in the deck.</li>
 *   <li>Maximum 4 copies of any card by name, except Basic Energy (unlimited).</li>
 *   <li>Maximum 1 ACE SPEC card in the entire deck.</li>
 *   <li>Maximum 3 different Energy types.</li>
 *   <li>At least 1 Basic Pokémon.</li>
 *   <li>Player must not exceed 25 total decks.</li>
 * </ul>
 */
@Component
public class DeckValidator {

    private static final int REQUIRED_DECK_SIZE = 60;
    private static final int MAX_CARD_COPIES = 4;
    private static final int MAX_ACE_SPEC_COPIES = 1;
    private static final int MAX_ENERGY_TYPES = 3;
    private static final int MAX_DECKS_PER_PLAYER = 25;

    private static final String SUPERTYPE_POKEMON = "Pokémon";
    private static final String SUPERTYPE_ENERGY = "Energy";
    private static final String SUBTYPE_BASIC = "Basic";
    private static final String SUBTYPE_BASIC_ENERGY = "Basic Energy";
    private static final String RARITY_ACE_SPEC = "ACE SPEC";

    // ── Orchestrator ──────────────────────────────────────────────────────────

    /**
     * Runs all deck validation rules and aggregates every issue found.
     *
     * <p>Unlike early-exit strategies, this method always executes every rule so
     * the player receives a complete list of problems to fix in one pass.
     *
     * @param deck the list of cards to validate; must not be {@code null}
     * @return a {@link DeckValidationResult} that is valid only when every rule passes;
     *         otherwise contains the full list of {@link ValidationIssue} objects
     */
    public DeckValidationResult isValidDeck(List<CardResponseDto> deck) {
        if (deck == null) {
            return DeckValidationResult.failure(List.of(ValidationIssue.builder()
                    .code("INVALID_DECK_SIZE")
                    .message("The deck must have exactly " + REQUIRED_DECK_SIZE + " cards (current: 0)")
                    .build()));
        }

        List<ValidationIssue> issues = new ArrayList<>();

        if (!validateDeckSize(deck)) {
            issues.add(ValidationIssue.builder()
                    .code("INVALID_DECK_SIZE")
                    .message("The deck must have exactly " + REQUIRED_DECK_SIZE
                             + " cards (current: " + deck.size() + ")")
                    .build());
        }

        issues.addAll(validateCardLimits(deck));

        if (!validateEnergyTypes(deck)) {
            long distinctTypes = countDistinctEnergyTypes(deck);
            issues.add(ValidationIssue.builder()
                    .code("TOO_MANY_ENERGY_TYPES")
                    .message("The deck cannot have more than " + MAX_ENERGY_TYPES
                             + " different energy types (current: " + distinctTypes + ")")
                    .build());
        }

        if (!validateHasBasicPokemon(deck)) {
            issues.add(ValidationIssue.builder()
                    .code("NO_BASIC_POKEMON")
                    .message("The deck must have at least 1 Basic Pokémon")
                    .build());
        }

        return issues.isEmpty() ? DeckValidationResult.ok() : DeckValidationResult.failure(issues);
    }

    // ── Individual rules ──────────────────────────────────────────────────────

    /**
     * Validates that the deck contains exactly 60 cards.
     *
     * @param deck the list of cards to check
     * @return {@code true} if the deck has exactly {@value #REQUIRED_DECK_SIZE} cards
     */
    public boolean validateDeckSize(List<CardResponseDto> deck) {
        return deck != null && deck.size() == REQUIRED_DECK_SIZE;
    }

    /**
     * Validates per-card copy limits across the deck.
     *
     * <p>Rules applied:
     * <ul>
     *   <li>Cards whose subtype list contains {@code "Basic Energy"} are exempt from the
     *       4-copy limit and may appear any number of times.</li>
     *   <li>All other cards may appear at most {@value #MAX_CARD_COPIES} times by name
     *       (case-insensitive comparison).</li>
     *   <li>Cards with {@code rarity = "ACE SPEC"} may appear at most
     *       {@value #MAX_ACE_SPEC_COPIES} time in the entire deck regardless of name.</li>
     * </ul>
     *
     * @param deck the list of cards to check; must not be {@code null}
     * @return a list of {@link ValidationIssue} objects, one per violated rule;
     *         empty if every card is within its allowed copy count
     */
    public List<ValidationIssue> validateCardLimits(List<CardResponseDto> deck) {
        List<ValidationIssue> issues = new ArrayList<>();

        Map<String, Long> countsByName = deck.stream()
                .filter(card -> !isBasicEnergy(card))
                .filter(card -> card.name() != null)
                .collect(Collectors.groupingBy(
                        card -> card.name().toLowerCase(),
                        Collectors.counting()
                ));

        countsByName.forEach((name, count) -> {
            if (count > MAX_CARD_COPIES) {
                issues.add(ValidationIssue.builder()
                        .code("CARD_LIMIT_EXCEEDED")
                        .message("Cannot have more than " + MAX_CARD_COPIES
                                 + " copies of the card: " + name)
                        .build());
            }
        });

        long aceSpecCount = deck.stream()
                .filter(this::isAceSpec)
                .count();

        if (aceSpecCount > MAX_ACE_SPEC_COPIES) {
            issues.add(ValidationIssue.builder()
                    .code("ACE_SPEC_LIMIT_EXCEEDED")
                    .message("Cannot have more than " + MAX_ACE_SPEC_COPIES
                             + " ACE SPEC card in the deck (current: " + aceSpecCount + ")")
                    .build());
        }

        return issues;
    }

    /**
     * Validates that the deck uses no more than 3 different Energy types.
     *
     * <p>Only cards with {@code supertype = "Energy"} are counted.
     * The distinct types are derived from each energy card's {@code types} list.
     *
     * @param deck the list of cards to check; must not be {@code null}
     * @return {@code true} if the number of distinct energy types is {@value #MAX_ENERGY_TYPES} or fewer
     */
    public boolean validateEnergyTypes(List<CardResponseDto> deck) {
        return countDistinctEnergyTypes(deck) <= MAX_ENERGY_TYPES;
    }

    /**
     * Validates that the deck contains at least one Basic Pokémon.
     *
     * <p>A card qualifies as a Basic Pokémon when its {@code supertype} is
     * {@code "Pokémon"} <em>and</em> its {@code subtypes} list contains {@code "Basic"}.
     *
     * @param deck the list of cards to check; must not be {@code null}
     * @return {@code true} if at least one Basic Pokémon is present
     */
    public boolean validateHasBasicPokemon(List<CardResponseDto> deck) {
        return deck.stream().anyMatch(this::isBasicPokemon);
    }

    /**
     * Validates that the player has not exceeded the maximum number of allowed decks.
     *
     * <p>This check must be performed before persisting a new deck to give the player
     * a clear error message before the database trigger fires.
     *
     * @param currentDeckCount the number of decks the player currently owns
     * @return {@code true} if the player can still create another deck
     */
    public boolean validateMaxDecks(int currentDeckCount) {
        return currentDeckCount < MAX_DECKS_PER_PLAYER;
    }

    /**
     * Validates that no Special Energy card appears more than {@value #MAX_CARD_COPIES} times
     * in the deck (by name, case-insensitive).
     *
     * <p>A card is considered Special Energy when its {@code supertype} is {@code "Energy"}
     * and its subtypes list does <em>not</em> contain {@code "Basic Energy"} or {@code "Basic"}.
     *
     * @param deck the list of cards to check; must not be {@code null}
     * @return a list of {@link ValidationIssue} objects for each Special Energy that exceeds the limit
     */
    public List<ValidationIssue> validateSpecialEnergyLimit(List<CardResponseDto> deck) {
        List<ValidationIssue> issues = new ArrayList<>();

        Map<String, Long> specialEnergyCounts = deck.stream()
                .filter(this::isSpecialEnergy)
                .filter(c -> c.name() != null)
                .collect(Collectors.groupingBy(
                        c -> c.name().toLowerCase(),
                        Collectors.counting()
                ));

        specialEnergyCounts.forEach((name, count) -> {
            if (count > MAX_CARD_COPIES) {
                issues.add(ValidationIssue.builder()
                        .code("SPECIAL_ENERGY_LIMIT_EXCEEDED")
                        .message("Cannot have more than " + MAX_CARD_COPIES
                                 + " copies of Special Energy: " + name)
                        .build());
            }
        });

        return issues;
    }

    /**
     * Validates that there is at most {@value #MAX_ACE_SPEC_COPIES} ACE SPEC card in the deck.
     *
     * @param deck the list of cards to check; must not be {@code null}
     * @return a list with one {@link ValidationIssue} if the limit is exceeded, otherwise empty
     */
    public List<ValidationIssue> validateAceTacticoLimit(List<CardResponseDto> deck) {
        long aceSpecCount = deck.stream().filter(this::isAceSpec).count();
        if (aceSpecCount > MAX_ACE_SPEC_COPIES) {
            return List.of(ValidationIssue.builder()
                    .code("ACE_SPEC_LIMIT_EXCEEDED")
                    .message("Cannot have more than " + MAX_ACE_SPEC_COPIES
                             + " ACE SPEC card in the deck (current: " + aceSpecCount + ")")
                    .build());
        }
        return List.of();
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    /**
     * Returns the number of distinct energy types across all Energy cards in the deck.
     *
     * @param deck list of cards
     * @return count of distinct energy type strings
     */
    private long countDistinctEnergyTypes(List<CardResponseDto> deck) {
        return deck.stream()
                .filter(card -> SUPERTYPE_ENERGY.equalsIgnoreCase(card.supertype()))
                .flatMap(card -> card.types() != null ? card.types().stream() : java.util.stream.Stream.empty())
                .map(String::toLowerCase)
                .distinct()
                .count();
    }

    /**
     * Returns {@code true} if the card is a Basic Energy card (exempt from the 4-copy limit).
     * A card is considered Basic Energy when its subtypes list contains {@code "Basic Energy"}.
     *
     * @param card the card to inspect
     * @return {@code true} if the card is a Basic Energy
     */
    private boolean isBasicEnergy(CardResponseDto card) {
        if (!SUPERTYPE_ENERGY.equalsIgnoreCase(card.supertype())) return false;
        if (card.subtypes() == null) return false;
        return card.subtypes().stream()
                   .anyMatch(s -> SUBTYPE_BASIC_ENERGY.equalsIgnoreCase(s)
                               || SUBTYPE_BASIC.equalsIgnoreCase(s));
    }

    /**
     * Returns {@code true} if the card is a Basic Pokémon
     * (supertype "Pokémon" and subtype "Basic").
     *
     * @param card the card to inspect
     * @return {@code true} if the card qualifies as a Basic Pokémon
     */
    private boolean isBasicPokemon(CardResponseDto card) {
        return SUPERTYPE_POKEMON.equalsIgnoreCase(card.supertype())
               && card.subtypes() != null
               && card.subtypes().stream()
                      .anyMatch(s -> SUBTYPE_BASIC.equalsIgnoreCase(s));
    }

    /**
     * Returns {@code true} if the card has ACE SPEC rarity.
     *
     * @param card the card to inspect
     * @return {@code true} if the card's rarity equals {@code "ACE SPEC"}
     */
    private boolean isAceSpec(CardResponseDto card) {
        return RARITY_ACE_SPEC.equalsIgnoreCase(card.rarity());
    }

    private boolean isSpecialEnergy(CardResponseDto card) {
        return SUPERTYPE_ENERGY.equalsIgnoreCase(card.supertype()) && !isBasicEnergy(card);
    }
}
