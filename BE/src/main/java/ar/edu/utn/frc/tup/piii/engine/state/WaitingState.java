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
 * Game is created but not yet started — waiting for both players to select their decks.
 * Transitions to SetupState once both players have confirmed their deck selection.
 */
public class WaitingState implements GameState {

    @Override
    public TurnPhaseTypeEnum getCurrentPhase() {
        return TurnPhaseTypeEnum.SETUP;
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
        throw new UnsupportedOperationException("Cannot take prize cards while waiting for game start");
    }

    @Override
    public void discardCard(Card card) {
        throw new UnsupportedOperationException("Cannot discard cards while waiting for game start");
    }
}
