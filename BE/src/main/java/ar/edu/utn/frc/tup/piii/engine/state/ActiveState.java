package ar.edu.utn.frc.tup.piii.engine.state;

import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.chain.DamageModifier;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.TrainerCard;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Match is in progress.
 * Holds per-player in-memory state: hand, deck, bench, activePokemon, prizeCards, discardPile.
 * Delegates turn phase management to TurnManager.
 * Transitions to FinishedState when a victory condition is detected.
 */
public class ActiveState implements GameState {

    private final UUID gameId;
    private final Map<UUID, PlayerGameState> playerStates;
    private TurnPhaseTypeEnum currentPhase;
    private final Map<String, List<DamageModifier>> persistentModifiers;
    private UUID currentTurnPlayerId;
    private int turnNumber = 1;

    public ActiveState(UUID gameId, Map<UUID, PlayerGameState> playerStates,
                       TurnPhaseTypeEnum initialPhase) {
        this.gameId = gameId;
        this.playerStates = new HashMap<>(playerStates);
        this.currentPhase = initialPhase;
        this.persistentModifiers = new HashMap<>();
        this.currentTurnPlayerId = playerStates.keySet().iterator().next();
    }

    /** Current turn number, used to gate evolutions and Pokémon entry rules. */
    public int getTurnNumber() { return turnNumber; }

    public void setTurnNumber(int turnNumber) { this.turnNumber = turnNumber; }

    // ─── Per-turn action flags ────────────────────────────────────────────────
    // Kept on the state (not on MainPhase) so they are captured by state snapshots (RF-05).

    private boolean energyAttachedThisTurn;
    private boolean retreatedThisTurn;
    private boolean supporterPlayedThisTurn;

    /** The Stadium card currently in the shared zone (null if none). */
    private TrainerCard stadiumCard;

    public boolean isEnergyAttachedThisTurn() { return energyAttachedThisTurn; }
    public void setEnergyAttachedThisTurn(boolean v) { this.energyAttachedThisTurn = v; }
    public boolean isRetreatedThisTurn() { return retreatedThisTurn; }
    public void setRetreatedThisTurn(boolean v) { this.retreatedThisTurn = v; }
    public boolean isSupporterPlayedThisTurn() { return supporterPlayedThisTurn; }
    public void setSupporterPlayedThisTurn(boolean v) { this.supporterPlayedThisTurn = v; }

    public TrainerCard getStadiumCard() { return stadiumCard; }
    public void setStadiumCard(TrainerCard card) { this.stadiumCard = card; }

    /** Clears the per-turn action flags at the start of each Main phase. */
    public void resetTurnFlags() {
        energyAttachedThisTurn = false;
        retreatedThisTurn = false;
        supporterPlayedThisTurn = false;
    }

    @Override
    public UUID getGameId() { return gameId; }

    @Override
    public UUID getCurrentTurnPlayerId() { return currentTurnPlayerId; }

    @Override
    public void setCurrentTurnPlayerId(UUID playerId) { this.currentTurnPlayerId = playerId; }

    @Override
    public UUID getOpponentPlayerId(UUID currentPlayerId) {
        return playerStates.keySet().stream()
                .filter(id -> !id.equals(currentPlayerId))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No opponent found for player: " + currentPlayerId));
    }

    @Override
    public Optional<PokemonCard> getActivePokemon(UUID playerId) {
        PlayerGameState ps = playerStates.get(playerId);
        return ps == null ? Optional.empty() : Optional.ofNullable(ps.getActivePokemon());
    }

    @Override
    public int getDeckSize(UUID playerId) {
        return requirePlayerState(playerId).getDeckSize();
    }

    @Override
    public Optional<PokemonCard> findPokemonById(UUID id) {
        String idStr = id.toString();
        return playerStates.values().stream()
                .flatMap(ps -> ps.getAllPokemon().stream())
                .filter(p -> idStr.equals(p.getId()))
                .findFirst();
    }

    @Override
    public TurnPhaseTypeEnum getCurrentPhase() {
        return currentPhase;
    }

    public void setCurrentPhase(TurnPhaseTypeEnum phase) {
        this.currentPhase = phase;
    }

    @Override
    public Optional<PokemonCard> getOpponentActivePokemon(PokemonCard attacker) {
        String attackerId = attacker.getId();
        return playerStates.values().stream()
                .filter(ps -> ps.getAllPokemon().stream()
                        .noneMatch(p -> p.getId().equals(attackerId)))
                .map(PlayerGameState::getActivePokemon)
                .filter(p -> p != null)
                .findFirst();
    }

    @Override
    public List<DamageModifier> getPersistentModifiers(String pokemonId) {
        return persistentModifiers.getOrDefault(pokemonId, Collections.emptyList());
    }

    @Override
    public List<PokemonCard> getBench(UUID playerId) {
        return requirePlayerState(playerId).getBench();
    }

    @Override
    public List<Card> getPrizeCards(UUID playerId) {
        return requirePlayerState(playerId).getPrizeCards();
    }

    @Override
    public Card takePrizeCard(UUID playerId) {
        return requirePlayerState(playerId).takePrizeCard();
    }

    @Override
    public void discardCard(Card card) {
        for (PlayerGameState ps : playerStates.values()) {
            if (ps.getHand().contains(card) || ps.getBench().contains(card)) {
                ps.addToDiscard(card);
                ps.removeFromHand(card);
                return;
            }
        }
    }

    public void addPersistentModifier(String pokemonId, DamageModifier modifier) {
        persistentModifiers.computeIfAbsent(pokemonId, k -> new ArrayList<>()).add(modifier);
    }

    public PlayerGameState getPlayerState(UUID playerId) {
        return playerStates.get(playerId);
    }

    public Map<UUID, PlayerGameState> getAllPlayerStates() {
        return Collections.unmodifiableMap(playerStates);
    }

    private PlayerGameState requirePlayerState(UUID playerId) {
        PlayerGameState ps = playerStates.get(playerId);
        if (ps == null) {
            throw new IllegalArgumentException("Player not found in game: " + playerId);
        }
        return ps;
    }
}
