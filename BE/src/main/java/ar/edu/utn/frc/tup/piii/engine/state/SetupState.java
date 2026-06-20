package ar.edu.utn.frc.tup.piii.engine.state;

import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.chain.DamageModifier;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Board preparation phase.
 * Both players shuffle their decks, draw 7-card initial hands, perform mulligans if needed,
 * place their Active and Bench Pokémon, and take 6 prize cards.
 * Transitions to ActiveState when both players have completed setup.
 */
public class SetupState implements GameState {

    private final UUID gameId;
    private final Map<UUID, PlayerGameState> playerStates;
    private final Map<UUID, Boolean> activeConfirmed;

    public SetupState(UUID gameId, Map<UUID, PlayerGameState> playerStates) {
        this.gameId = gameId;
        this.playerStates = new HashMap<>(playerStates);
        this.activeConfirmed = new HashMap<>();
        playerStates.keySet().forEach(id -> activeConfirmed.put(id, false));
    }

    @Override
    public TurnPhaseTypeEnum getCurrentPhase() {
        return TurnPhaseTypeEnum.SETUP;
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
    public Optional<PokemonCard> getOpponentActivePokemon(PokemonCard attacker) {
        return Optional.empty();
    }

    @Override
    public List<DamageModifier> getPersistentModifiers(String pokemonId) {
        return Collections.emptyList();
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
        // no discard during setup
    }

    public void confirmActivePokemon(UUID playerId) {
        activeConfirmed.put(playerId, true);
    }

    public boolean bothPlayersConfirmed() {
        return activeConfirmed.values().stream().allMatch(Boolean::booleanValue);
    }

    public PlayerGameState getPlayerState(UUID playerId) {
        return playerStates.get(playerId);
    }

    public Map<UUID, PlayerGameState> getAllPlayerStates() {
        return Collections.unmodifiableMap(playerStates);
    }

    public UUID getGameId() { return gameId; }

    private PlayerGameState requirePlayerState(UUID playerId) {
        PlayerGameState ps = playerStates.get(playerId);
        if (ps == null) {
            throw new IllegalArgumentException("Player not found in setup: " + playerId);
        }
        return ps;
    }
}
