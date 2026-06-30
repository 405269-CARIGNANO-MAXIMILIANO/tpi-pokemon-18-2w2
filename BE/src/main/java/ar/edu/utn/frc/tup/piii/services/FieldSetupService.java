package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;

import java.util.List;
import java.util.UUID;

public interface FieldSetupService {

    DeckEntity selectDeckForBattle(UUID playerId, UUID deckId, boolean soloMode);

    List<DeckEntity> getValidDecks(UUID playerId);

    void setupStartingHand(PlayerGameState playerState);

    int applyMulligan(UUID gameId, PlayerGameState playerState);

    int applyMulliganBonus(UUID gameId, PlayerGameState player, int opponentMulliganCount);

    void setupPrizeCards(PlayerGameState playerState);

    void placeActivePokemon(PlayerGameState playerState, PokemonCard pokemon);

    void placeBenchPokemon(PlayerGameState playerState, PokemonCard pokemon);

    UUID determineStartingPlayer(UUID gameId, UUID player1Id, UUID player2Id);

    void configureInitialField(GameState state);

    boolean isSetupComplete(GameState state);
}
