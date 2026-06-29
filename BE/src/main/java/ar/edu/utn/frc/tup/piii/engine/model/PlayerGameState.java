package ar.edu.utn.frc.tup.piii.engine.model;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Holds the in-memory per-player state during an active game session.
 */
public class PlayerGameState {

    private final UUID playerId;
    private final List<Card> deck;
    private final List<Card> hand;
    private final List<PokemonCard> bench;
    private PokemonCard activePokemon;
    private final List<Card> prizeCards;
    private final List<Card> discardPile;
    private int points;
    private int mulliganCount;
    private boolean firstTurnDrawSkipped;

    public PlayerGameState(UUID playerId, List<Card> deck) {
        this.playerId = Objects.requireNonNull(playerId);
        this.deck = new ArrayList<>(Objects.requireNonNull(deck));
        this.hand = new ArrayList<>();
        this.bench = new ArrayList<>();
        this.prizeCards = new ArrayList<>();
        this.discardPile = new ArrayList<>();
        this.points = 0;
        this.mulliganCount = 0;
        this.firstTurnDrawSkipped = false;
    }

    public void shuffle() {
        Collections.shuffle(deck);
    }

    public List<Card> drawCards(int count) {
        int actual = Math.min(count, deck.size());
        List<Card> drawn = new ArrayList<>(deck.subList(0, actual));
        deck.subList(0, actual).clear();
        hand.addAll(drawn);
        return Collections.unmodifiableList(drawn);
    }

    public Card drawOneCard() {
        if (deck.isEmpty()) return null;
        Card card = deck.remove(0);
        hand.add(card);
        return card;
    }

    public void returnHandToDeck() {
        deck.addAll(hand);
        hand.clear();
    }

    /**
     * Moves up to {@code count} Energy cards from the deck into the hand. Used to seed the
     * human's opening hand so energy is available to attach interactively.
     *
     * @return the number of energy cards moved
     */
    public int moveEnergyToHand(int count) {
        if (count <= 0) return 0;
        List<Card> picked = new ArrayList<>();
        for (Card c : deck) {
            if (picked.size() >= count) break;
            if (c instanceof EnergyCard) picked.add(c);
        }
        deck.removeAll(picked);
        hand.addAll(picked);
        return picked.size();
    }

    /** Moves up to {@code count} Basic Energy cards from the deck to the hand. */
    public int moveBasicEnergyToHand(int count) {
        if (count <= 0) return 0;
        List<Card> picked = new ArrayList<>();
        for (Card c : deck) {
            if (picked.size() >= count) break;
            if (c instanceof EnergyCard ec && ec.isBasic()) picked.add(c);
        }
        deck.removeAll(picked);
        hand.addAll(picked);
        return picked.size();
    }

    public void setupPrizeCards(int count) {
        int actual = Math.min(count, deck.size());
        prizeCards.addAll(deck.subList(0, actual));
        deck.subList(0, actual).clear();
    }

    public Card takePrizeCard() {
        if (prizeCards.isEmpty()) {
            throw new IllegalStateException("No prize cards left for player " + playerId);
        }
        Card card = prizeCards.remove(0);
        hand.add(card);
        return card;
    }

    public void addToDiscard(Card card) {
        discardPile.add(Objects.requireNonNull(card));
    }

    /** Adds a card directly to the hand (used to seed starting energy). */
    public void addToHand(Card card) {
        hand.add(Objects.requireNonNull(card));
    }

    public void removeFromHand(Card card) {
        hand.remove(card);
    }

    public boolean setActivePokemon(PokemonCard pokemon) {
        if (activePokemon != null) return false;
        this.activePokemon = pokemon;
        hand.remove(pokemon);
        return true;
    }

    public boolean addToBench(PokemonCard pokemon) {
        if (bench.size() >= 5) return false;
        bench.add(pokemon);
        hand.remove(pokemon);
        return true;
    }

    /**
     * Discards the knocked-out Active Pokémon and promotes the first Bench Pokémon to Active.
     *
     * @return the new Active Pokémon, or {@code null} if the Bench was empty (player has no Pokémon left)
     */
    public PokemonCard knockOutActiveAndPromote() {
        if (activePokemon != null) {
            discardToolIfPresent(activePokemon);
            discardPile.add(activePokemon);
            activePokemon = null;
        }
        if (!bench.isEmpty()) {
            activePokemon = bench.remove(0);
        }
        return activePokemon;
    }

    /**
     * Discards the knocked-out Active Pokémon without promoting a replacement, leaving the
     * Active slot empty so the owner can choose which Bench Pokémon to promote.
     */
    public void knockOutActive() {
        if (activePokemon != null) {
            discardToolIfPresent(activePokemon);
            discardPile.add(activePokemon);
            activePokemon = null;
        }
    }

    /**
     * Promotes a Bench Pokémon to the empty Active slot.
     *
     * @return {@code false} if there is already an Active Pokémon or the card is not on the Bench
     */
    public boolean promoteFromBench(PokemonCard benchPokemon) {
        if (activePokemon != null || benchPokemon == null) return false;
        if (!bench.remove(benchPokemon)) return false;
        activePokemon = benchPokemon;
        return true;
    }

    /** Finds a card currently in this player's hand by its id. */
    public Optional<Card> findInHandById(String cardId) {
        if (cardId == null) return Optional.empty();
        return hand.stream().filter(c -> cardId.equals(c.getId())).findFirst();
    }

    /** Finds a Pokémon in play (Active or Bench) by its id. */
    public Optional<PokemonCard> findInPlayById(String pokemonId) {
        if (pokemonId == null) return Optional.empty();
        return getAllPokemon().stream().filter(p -> pokemonId.equals(p.getId())).findFirst();
    }

    /**
     * Retreats the Active Pokémon, swapping it with the given Bench Pokémon and paying the
     * retreat cost by discarding {@code retreatCost} attached energy cards from the Active.
     *
     * @return {@code false} if there is no Active Pokémon, the replacement is not on the Bench,
     *         or the Active does not have enough attached energy to pay the cost
     */
    public boolean retreatActive(PokemonCard benchReplacement, int retreatCost) {
        if (activePokemon == null || benchReplacement == null) return false;
        if (activePokemon.getAttachedEnergies().size() < retreatCost) return false;
        if (!bench.remove(benchReplacement)) return false;

        List<EnergyCard> paid = activePokemon.detachEnergies(retreatCost);
        discardPile.addAll(paid);

        bench.add(activePokemon);
        activePokemon = benchReplacement;
        return true;
    }

    /**
     * Evolves {@code target} (Active or Bench) into {@code evolution}, carrying over damage
     * counters and attached energies. Special conditions are cleared (the evolution is a new card).
     * The evolution card is removed from the hand.
     *
     * @return {@code false} if the target is not in play or the evolution is not in hand
     */
    public boolean evolve(PokemonCard target, PokemonCard evolution) {
        if (target == null || evolution == null) return false;
        if (!hand.contains(evolution)) return false;

        evolution.addDamageCounters(target.getDamageCounters());
        target.getAttachedEnergies().forEach(evolution::attachEnergy);
        if (target.getEquippedTool() != null) {
            evolution.equipTool(target.getEquippedTool());
        }
        evolution.setPreviousEvolution(target);

        if (activePokemon == target) {
            activePokemon = evolution;
        } else {
            int idx = bench.indexOf(target);
            if (idx < 0) return false;
            bench.set(idx, evolution);
        }
        hand.remove(evolution);
        return true;
    }

    public boolean evolveFromDeck(PokemonCard target, PokemonCard evolution) {
        if (target == null || evolution == null) return false;
        evolution.addDamageCounters(target.getDamageCounters());
        target.getAttachedEnergies().forEach(evolution::attachEnergy);
        if (target.getEquippedTool() != null) {
            evolution.equipTool(target.getEquippedTool());
        }
        evolution.setPreviousEvolution(target);
        if (activePokemon == target) {
            activePokemon = evolution;
        } else {
            int idx = bench.indexOf(target);
            if (idx < 0) return false;
            bench.set(idx, evolution);
        }
        deck.remove(evolution);
        return true;
    }

    public void addPoints(int pts) {
        this.points += pts;
    }

    public void incrementMulliganCount() {
        this.mulliganCount++;
    }

    public boolean hasPokemonInPlay() {
        return activePokemon != null || !bench.isEmpty();
    }

    public List<PokemonCard> getAllPokemon() {
        List<PokemonCard> all = new ArrayList<>();
        if (activePokemon != null) all.add(activePokemon);
        all.addAll(bench);
        return Collections.unmodifiableList(all);
    }

    private void discardToolIfPresent(PokemonCard pokemon) {
        var tool = pokemon.detachTool();
        if (tool != null) discardPile.add(tool);
    }

    /** Removes the active Pokémon from its slot without discarding it. Returns the card, or null. */
    public PokemonCard removeActivePokemon() {
        PokemonCard p = activePokemon;
        activePokemon = null;
        return p;
    }

    /** Removes a Pokémon from the bench without discarding it. Returns false if not found. */
    public boolean removeFromBench(PokemonCard pokemon) {
        return bench.remove(pokemon);
    }

    /** Adds a card directly to the deck (bottom). */
    public void returnCardToDeck(Card card) {
        if (card != null) deck.add(card);
    }

    /** Adds a card to the top of the deck (index 0). */
    public void addToTopOfDeck(Card card) {
        if (card != null) deck.add(0, card);
    }

    /** Removes a card from the discard pile. Returns true if found and removed. */
    public boolean removeFromDiscard(Card card) {
        return discardPile.remove(card);
    }

    /** Returns an unmodifiable view of the top N cards of the deck without removing them. */
    public List<Card> peekTopCards(int count) {
        int n = Math.min(count, deck.size());
        return Collections.unmodifiableList(deck.subList(0, n));
    }

    /** Removes and returns the top N cards from the deck. */
    public List<Card> removeTopCards(int count) {
        int n = Math.min(count, deck.size());
        List<Card> removed = new ArrayList<>(deck.subList(0, n));
        deck.subList(0, n).clear();
        return removed;
    }

    public UUID getPlayerId() { return playerId; }
    public List<Card> getDeck() { return Collections.unmodifiableList(deck); }
    public List<Card> getHand() { return Collections.unmodifiableList(hand); }
    public List<PokemonCard> getBench() { return Collections.unmodifiableList(bench); }
    public PokemonCard getActivePokemon() { return activePokemon; }
    public List<Card> getPrizeCards() { return Collections.unmodifiableList(prizeCards); }
    public List<Card> getDiscardPile() { return Collections.unmodifiableList(discardPile); }
    public int getPoints() { return points; }
    public int getMulliganCount() { return mulliganCount; }
    public int getDeckSize() { return deck.size(); }
    public boolean isFirstTurnDrawSkipped() { return firstTurnDrawSkipped; }
    public void setFirstTurnDrawSkipped(boolean skipped) { this.firstTurnDrawSkipped = skipped; }
}
