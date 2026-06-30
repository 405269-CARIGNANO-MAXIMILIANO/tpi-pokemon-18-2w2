package ar.edu.utn.frc.tup.piii.services.impl;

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
import ar.edu.utn.frc.tup.piii.services.AiPlayerService;
import ar.edu.utn.frc.tup.piii.services.CardCacheChainService;
import ar.edu.utn.frc.tup.piii.services.FieldSetupService;
import ar.edu.utn.frc.tup.piii.services.GameBootstrapService;
import ar.edu.utn.frc.tup.piii.services.GameEngineService;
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

@Service
@RequiredArgsConstructor
@Slf4j
public class GameBootstrapServiceImpl implements GameBootstrapService {

    private final GameEngineService gameEngineService;
    private final FieldSetupService fieldSetupService;
    private final EngineCardFactory cardFactory;
    private final CardCacheChainService cardCacheService;
    private final DeckRepository deckRepository;
    private final AiPlayerService aiPlayerService;

    private static final String ENERGY_CARD_ID = "xy1-132";
    private static final int ENERGY_PER_POKEMON = 4;
    private static final int HUMAN_STARTING_ENERGY_IN_HAND = 5;

    @Override
    @Transactional
    public UUID startSoloGame(UUID playerId, DeckEntity playerDeck) {
        DeckEntity aiDeck = deckRepository.findByPlayerIdAndIsValid(AI_OPPONENT_ID, true).stream()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "AI opponent has no valid deck seeded (player " + AI_OPPONENT_ID + ")"));

        UUID gameId = gameEngineService.createNewGame(playerId, AI_OPPONENT_ID);

        PlayerGameState playerState = new PlayerGameState(playerId, loadDeck(playerDeck.getCards()));
        PlayerGameState aiState = new PlayerGameState(AI_OPPONENT_ID, loadDeck(aiDeck.getCards()));

        dealAndPlace(gameId, playerState, false, false);
        dealAndPlace(gameId, aiState, true, false);

        fieldSetupService.applyMulliganBonus(gameId, playerState, aiState.getMulliganCount());
        fieldSetupService.applyMulliganBonus(gameId, aiState, playerState.getMulliganCount());

        gameEngineService.startSetup(gameId, playerState, aiState);
        fieldSetupService.determineStartingPlayer(gameId, playerId, AI_OPPONENT_ID);

        log.info("Solo game {} bootstrapped (awaiting human Active choice) — player {} vs AI {}",
                gameId, playerId, AI_OPPONENT_ID);
        return gameId;
    }

    @Override
    @Transactional
    public UUID startPvpGame(UUID player1Id, DeckEntity deck1, UUID player2Id, DeckEntity deck2) {
        UUID gameId = gameEngineService.createNewGame(player1Id, player2Id);

        PlayerGameState player1State = new PlayerGameState(player1Id, loadDeck(deck1.getCards()));
        PlayerGameState player2State = new PlayerGameState(player2Id, loadDeck(deck2.getCards()));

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

    private void dealAndPlace(UUID gameId, PlayerGameState state, boolean autoPlace, boolean preEnergize) {
        fieldSetupService.setupStartingHand(state);
        fieldSetupService.applyMulligan(gameId, state);
        if (autoPlace) {
            autoPlacePokemon(state);
        }
        if (preEnergize) {
            preEnergizeField(state);
        } else {
            seedStartingEnergy(state, HUMAN_STARTING_ENERGY_IN_HAND);
        }
        fieldSetupService.setupPrizeCards(state);
    }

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
