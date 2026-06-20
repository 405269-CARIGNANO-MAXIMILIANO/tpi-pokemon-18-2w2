package ar.edu.utn.frc.tup.piii.engine.state;

import ar.edu.utn.frc.tup.piii.engine.chain.DamageModifier;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * State pattern — represents a game match state.
 *
 * Implementations: WaitingState, SetupState, ActiveState, FinishedState.
 *
 * Each state defines which actions are valid and how to transition to the next state.
 */
public interface GameState {

    default UUID getGameId() {
        throw new UnsupportedOperationException("getGameId not implemented for " + getClass().getSimpleName());
    }

    default Optional<PokemonCard> findPokemonById(UUID id) {
        throw new UnsupportedOperationException("findPokemonById not implemented for " + getClass().getSimpleName());
    }

    default TurnPhaseTypeEnum getCurrentPhase() {
        throw new UnsupportedOperationException("getCurrentPhase not implemented for " + getClass().getSimpleName());
    }

    default Optional<PokemonCard> getActivePokemon(UUID playerId) {
        throw new UnsupportedOperationException("getActivePokemon not implemented for " + getClass().getSimpleName());
    }

    default Optional<PokemonCard> getOpponentActivePokemon(PokemonCard attacker) {
        throw new UnsupportedOperationException("getOpponentActivePokemon not implemented for " + getClass().getSimpleName());
    }

    default List<DamageModifier> getPersistentModifiers(String pokemonId) {
        return List.of();
    }

    default List<PokemonCard> getBench(UUID playerId) {
        throw new UnsupportedOperationException("getBench not implemented for " + getClass().getSimpleName());
    }

    default List<Card> getPrizeCards(UUID playerId) {
        throw new UnsupportedOperationException("getPrizeCards not implemented for " + getClass().getSimpleName());
    }

    default Card takePrizeCard(UUID playerId) {
        throw new UnsupportedOperationException("takePrizeCard not implemented for " + getClass().getSimpleName());
    }

    default void discardCard(Card card) {
        throw new UnsupportedOperationException("discardCard not implemented for " + getClass().getSimpleName());
    }

    default int getDeckSize(UUID playerId) {
        throw new UnsupportedOperationException("getDeckSize not implemented for " + getClass().getSimpleName());
    }

    default UUID getCurrentTurnPlayerId() {
        throw new UnsupportedOperationException("getCurrentTurnPlayerId not implemented for " + getClass().getSimpleName());
    }

    default void setCurrentTurnPlayerId(UUID playerId) {
        throw new UnsupportedOperationException("setCurrentTurnPlayerId not implemented for " + getClass().getSimpleName());
    }

    default UUID getOpponentPlayerId(UUID currentPlayerId) {
        throw new UnsupportedOperationException("getOpponentPlayerId not implemented for " + getClass().getSimpleName());
    }
}
