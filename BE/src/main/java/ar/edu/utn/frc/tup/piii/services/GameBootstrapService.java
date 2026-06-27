package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.engine.EngineCardFactory;
import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Bootstraps a solo battle end to end: loads both decks into the engine, deals starting hands,
 * auto-places the Basic Pokémon, sets prize cards and activates the game.
 *
 * <p>Scoped to SOLO (player vs the fixed AI opponent). The opponent's deck is seeded in the DB
 * (see the {@code AI_OPPONENT} Flyway seed). Pokémon placement is automatic: the first Basic in
 * hand becomes Active and the remaining Basics fill the bench (up to 5).</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class GameBootstrapService {

    /** Fixed AI opponent (seeded player + deck). */
    public static final UUID AI_OPPONENT_ID =
            UUID.fromString("00000000-0000-0000-0000-000000000001");

    private final GameEngineService gameEngineService;
    private final FieldSetupService fieldSetupService;
    private final EngineCardFactory cardFactory;
    private final CardCacheChainService cardCacheService;
    private final DeckRepository deckRepository;
    private final AiPlayerService aiPlayerService;

    /**
     * Creates and fully initialises a solo game for the player against the AI opponent.
     *
     * @param playerId   the human player
     * @param playerDeck the validated deck the player selected
     * @return the id of the created, already-ACTIVE game
     */
    @Transactional
    public UUID startSoloGame(UUID playerId, DeckEntity playerDeck) {
        DeckEntity aiDeck = deckRepository.findByPlayerIdAndIsValid(AI_OPPONENT_ID, true).stream()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "AI opponent has no valid deck seeded (player " + AI_OPPONENT_ID + ")"));

        UUID gameId = gameEngineService.createNewGame(playerId, AI_OPPONENT_ID);

        PlayerGameState playerState = new PlayerGameState(playerId, loadDeck(playerDeck.getCards()));
        PlayerGameState aiState = new PlayerGameState(AI_OPPONENT_ID, loadDeck(aiDeck.getCards()));

        // The human attaches energy interactively (1 per turn) — see MainPhase.handleAttachEnergy.
        // The AI is pre-energized so it can attack, since the AI driver does not attach energy.
        dealAndPlace(gameId, playerState, false);
        dealAndPlace(gameId, aiState, true);

        gameEngineService.startSetup(gameId, playerState, aiState);
        UUID firstPlayer = fieldSetupService.determineStartingPlayer(gameId, playerId, AI_OPPONENT_ID);
        gameEngineService.activateGame(gameId, firstPlayer);

        // If the coin toss put the AI first, let it play so control lands on the human.
        aiPlayerService.playAiTurnIfNeeded(gameId);

        log.info("Solo game {} bootstrapped — player {} vs AI {}", gameId, playerId, AI_OPPONENT_ID);
        return gameId;
    }

    /** Basic Grass Energy id in the XY1 set — matches the Grass Pokémon used in the seed decks. */
    private static final String ENERGY_CARD_ID = "xy1-132";
    /** Energy attached to each placed Pokémon so its attacks are usable (energy attach is stubbed). */
    private static final int ENERGY_PER_POKEMON = 4;

    private void dealAndPlace(UUID gameId, PlayerGameState state, boolean preEnergize) {
        fieldSetupService.setupStartingHand(state);
        fieldSetupService.applyMulligan(gameId, state);
        autoPlacePokemon(state);
        if (preEnergize) {
            preEnergizeField(state);
        }
        fieldSetupService.setupPrizeCards(state);
    }

    /**
     * Attaches energy to every Pokémon in play (Active + Bench). Interactive energy attachment is
     * still stubbed in the engine, so this lets attacks pass energy validation and the game progress.
     */
    private void preEnergizeField(PlayerGameState state) {
        var energyDto = cardCacheService.getCard(ENERGY_CARD_ID);
        if (energyDto.isEmpty()) {
            log.warn("Energy card {} not found in cache — Pokémon will not be energized", ENERGY_CARD_ID);
            return;
        }
        List<PokemonCard> inPlay = new ArrayList<>();
        if (state.getActivePokemon() != null) {
            inPlay.add(state.getActivePokemon());
        }
        inPlay.addAll(state.getBench());

        for (PokemonCard pokemon : inPlay) {
            for (int i = 0; i < ENERGY_PER_POKEMON; i++) {
                if (cardFactory.toEngineCard(energyDto.get()) instanceof EnergyCard energy) {
                    pokemon.attachEnergy(energy);
                }
            }
        }
    }

    /** Promotes the first Basic Pokémon in hand to Active and benches the rest (max 5). */
    private void autoPlacePokemon(PlayerGameState state) {
        List<PokemonCard> basics = state.getHand().stream()
                .filter(card -> card instanceof PokemonCard pokemon
                        && pokemon.getSubtype() == PokemonStage.BASIC)
                .map(PokemonCard.class::cast)
                .toList();

        if (basics.isEmpty()) {
            log.warn("Player {} has no Basic Pokémon to place after mulligans", state.getPlayerId());
            return;
        }

        fieldSetupService.placeActivePokemon(state, basics.get(0));
        for (int i = 1; i < basics.size() && state.getBench().size() < 5; i++) {
            fieldSetupService.placeBenchPokemon(state, basics.get(i));
        }
    }

    private List<Card> loadDeck(List<String> cardIds) {
        if (cardIds == null) {
            return new ArrayList<>();
        }
        List<Card> cards = new ArrayList<>();
        for (String id : cardIds) {
            cardCacheService.getCard(id)
                    .map(cardFactory::toEngineCard)
                    .ifPresent(cards::add);
        }
        cards.removeIf(Objects::isNull);
        return cards;
    }
}
