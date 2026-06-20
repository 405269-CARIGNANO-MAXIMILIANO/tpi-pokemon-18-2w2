package ar.edu.utn.frc.tup.piii.engine.state;

import ar.edu.utn.frc.tup.piii.engine.chain.DamageModifier;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Match has ended with a determined winner.
 * No further actions are valid in this state.
 */
public class FinishedState implements GameState {

    private final UUID winnerId;

    public FinishedState(UUID winnerId) {
        this.winnerId = winnerId;
    }

    public UUID getWinnerId() { return winnerId; }

    @Override
    public TurnPhaseTypeEnum getCurrentPhase() {
        return TurnPhaseTypeEnum.GAME_OVER;
    }

    @Override
    public Optional<PokemonCard> findPokemonById(UUID id) {
        return Optional.empty();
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
        return Collections.emptyList();
    }

    @Override
    public List<Card> getPrizeCards(UUID playerId) {
        return Collections.emptyList();
    }

    @Override
    public Card takePrizeCard(UUID playerId) {
        throw new UnsupportedOperationException("Game is already finished");
    }

    @Override
    public void discardCard(Card card) {
        throw new UnsupportedOperationException("Game is already finished");
    }
}
