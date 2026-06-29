package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.engine.EngineCardFactory;
import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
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

        // Human: keep all Basics in hand and pick the Active interactively during SETUP.
        //        Energy is seeded into the hand to attach (1 per turn) once the game is active.
        // AI:    auto-place its Active/Bench; energy is seeded into hand and attached 1-per-turn
        //        by the TurnDriver's autoAttachEnergy logic (no longer pre-energized at game start).
        dealAndPlace(gameId, playerState, false, false);
        dealAndPlace(gameId, aiState, true, false);

        // Official rule: each player draws 1 extra card per mulligan the OPPONENT performed.
        fieldSetupService.applyMulliganBonus(gameId, playerState, aiState.getMulliganCount());
        fieldSetupService.applyMulliganBonus(gameId, aiState, playerState.getMulliganCount());

        gameEngineService.startSetup(gameId, playerState, aiState);
        // Coin toss decides who starts; stored on the game. The match is activated only once the
        // human confirms their Active Pokémon (GameEngineService.chooseActiveAndStart).
        fieldSetupService.determineStartingPlayer(gameId, playerId, AI_OPPONENT_ID);

        log.info("Solo game {} bootstrapped (awaiting human Active choice) — player {} vs AI {}",
                gameId, playerId, AI_OPPONENT_ID);
        return gameId;
    }

    /**
     * Creates and fully initialises a PvP game between two human players.
     *
     * <p>Mirrors {@link #startSoloGame} but both sides are human: neither field is auto-placed
     * nor pre-energized — each player keeps their Basics in hand, gets usable energy seeded, and
     * picks their initial Active interactively during SETUP. The match activates once BOTH players
     * have confirmed their Active ({@code GameEngineService.chooseActiveAndStart}). The coin toss
     * decides who starts.</p>
     *
     * @return the id of the created game, left in SETUP awaiting both players' Active choice
     */
    @Transactional
    public UUID startPvpGame(UUID player1Id, DeckEntity deck1, UUID player2Id, DeckEntity deck2) {
        UUID gameId = gameEngineService.createNewGame(player1Id, player2Id);

        PlayerGameState player1State = new PlayerGameState(player1Id, loadDeck(deck1.getCards()));
        PlayerGameState player2State = new PlayerGameState(player2Id, loadDeck(deck2.getCards()));

        // Both humans: keep Basics in hand, pick the Active during SETUP, seed usable energy.
        dealAndPlace(gameId, player1State, false, false);
        dealAndPlace(gameId, player2State, false, false);

        fieldSetupService.applyMulliganBonus(gameId, player1State, player2State.getMulliganCount());
        fieldSetupService.applyMulliganBonus(gameId, player2State, player1State.getMulliganCount());

        gameEngineService.startSetup(gameId, player1State, player2State);
        fieldSetupService.determineStartingPlayer(gameId, player1Id, player2Id);

        log.info("PvP game {} bootstrapped (awaiting both Active choices) — {} vs {}",
                gameId, player1Id, player2Id);
        return gameId;
    }

    /** Basic Grass Energy id in the XY1 set — matches the Grass Pokémon used in the seed decks. */
    private static final String ENERGY_CARD_ID = "xy1-132";
    /** Energy attached to each placed Pokémon so its attacks are usable (energy attach is stubbed). */
    private static final int ENERGY_PER_POKEMON = 4;

    /** Energy cards seeded into the human's opening hand so attacks become reachable quickly. */
    private static final int HUMAN_STARTING_ENERGY_IN_HAND = 5;

    private void dealAndPlace(UUID gameId, PlayerGameState state, boolean autoPlace, boolean preEnergize) {
        fieldSetupService.setupStartingHand(state);
        fieldSetupService.applyMulligan(gameId, state);
        if (autoPlace) {
            autoPlacePokemon(state);
        }
        if (preEnergize) {
            // AI: pre-attach energy to its field (the AI driver does not attach energy itself).
            preEnergizeField(state);
        } else {
            // Human: guarantee usable energy in hand to attach interactively.
            seedStartingEnergy(state, HUMAN_STARTING_ENERGY_IN_HAND);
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

    /**
     * Guarantees the human can attach energy: takes real Energy cards from the deck first, then
     * tops up with basic Energy matching the types the player's Pokémon need, so the player always
     * has usable, correctly-typed energy in hand regardless of deck composition.
     */
    private void seedStartingEnergy(PlayerGameState state, int count) {
        int fromDeck = state.moveEnergyToHand(count);
        int remaining = count - fromDeck;
        if (remaining <= 0) {
            return;
        }
        List<EnergyTypeEnum> types = neededEnergyTypes(state);
        for (int i = 0; i < remaining; i++) {
            EnergyTypeEnum type = types.get(i % types.size());
            String name = capitalize(type.name()) + " Energy";
            state.addToHand(new EnergyCard(
                    "basic-" + type.name().toLowerCase(), name, List.of(), false,
                    type, List.of(type), true));
        }
        log.info("Jugador {} — sembradas {} energías ({} del mazo + {} básicas {})",
                state.getPlayerId(), count, fromDeck, remaining, types);
    }

    /** Distinct energy types the player's hand Pokémon need (falls back to GRASS). */
    private List<EnergyTypeEnum> neededEnergyTypes(PlayerGameState state) {
        Set<EnergyTypeEnum> needed = new LinkedHashSet<>();
        for (Card c : state.getHand()) {
            if (c instanceof PokemonCard pokemon) {
                needed.add(energyTypeFor(pokemon.getCardType()));
            }
        }
        if (needed.isEmpty()) {
            needed.add(EnergyTypeEnum.GRASS);
        }
        return new ArrayList<>(needed);
    }

    /** Maps a Pokémon's card type to the basic Energy type that powers it (Colorless/unknown → Grass). */
    private EnergyTypeEnum energyTypeFor(CardTypeEnum cardType) {
        if (cardType == null) {
            return EnergyTypeEnum.GRASS;
        }
        try {
            EnergyTypeEnum type = EnergyTypeEnum.valueOf(cardType.name());
            return type == EnergyTypeEnum.COLORLESS ? EnergyTypeEnum.GRASS : type;
        } catch (IllegalArgumentException ex) {
            return EnergyTypeEnum.GRASS;
        }
    }

    private String capitalize(String s) {
        return s.isEmpty() ? s : s.charAt(0) + s.substring(1).toLowerCase();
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
