package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.engine.MulliganChecker;
import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.SetupState;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerProgressEntity;
import ar.edu.utn.frc.tup.piii.enums.CoinResultEnum;
import ar.edu.utn.frc.tup.piii.enums.EventTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.GameStatusEnum;
import ar.edu.utn.frc.tup.piii.enums.SuperTypeEnum;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.repositories.GameRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerProgressRepository;
import ar.edu.utn.frc.tup.piii.services.CoinTossService;
import ar.edu.utn.frc.tup.piii.services.EventStoreService;
import ar.edu.utn.frc.tup.piii.services.FieldSetupService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class FieldSetupServiceImpl implements FieldSetupService {

    static final int INITIAL_HAND_SIZE = 7;
    static final int PRIZE_CARD_COUNT = 6;

    private final DeckRepository deckRepository;
    private final GameRepository gameRepository;
    private final PlayerProgressRepository progressRepository;
    private final MulliganChecker mulliganChecker;
    private final CoinTossService coinTossService;
    private final EventStoreService eventStore;

    @Override
    @Transactional(readOnly = true)
    public DeckEntity selectDeckForBattle(UUID playerId, UUID deckId, boolean soloMode) {
        DeckEntity deck = deckRepository.findById(deckId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Mazo no encontrado: " + deckId));

        if (!deck.getPlayerId().equals(playerId)) {
            throw new IllegalArgumentException("El mazo no pertenece al jugador");
        }
        if (!deck.isValid()) {
            throw new IllegalArgumentException(
                    "El mazo '" + deck.getName() + "' no es válido (is_valid=false). "
                    + "Verificá que tenga exactamente 60 cartas y cumpla las reglas.");
        }

        PlayerProgressEntity progress = progressRepository.findByPlayerId(playerId)
                .orElseThrow(() -> new IllegalStateException("Progreso no encontrado: " + playerId));

        if (!soloMode && !progress.isVersusModeUnlocked()) {
            throw new IllegalArgumentException(
                    "El modo versus no está desbloqueado. Alcanzá el nivel 10 para jugarlo.");
        }

        log.info("Jugador {} seleccionó el mazo '{}' para {}",
                playerId, deck.getName(), soloMode ? "modo solo" : "modo versus");
        return deck;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeckEntity> getValidDecks(UUID playerId) {
        return deckRepository.findByPlayerIdAndIsValid(playerId, true);
    }

    @Override
    public void setupStartingHand(PlayerGameState playerState) {
        playerState.shuffle();
        playerState.drawCards(INITIAL_HAND_SIZE);
        log.info("Jugador {} — mano inicial repartida ({} cartas)",
                playerState.getPlayerId(), INITIAL_HAND_SIZE);
    }

    @Override
    public int applyMulligan(UUID gameId, PlayerGameState playerState) {
        int mulligans = 0;

        while (mulliganChecker.isMulliganRequired(playerState.getHand())) {
            if (mulliganChecker.hasExceededLimit(mulligans)) {
                log.warn("Jugador {} alcanzó el límite de mulligans ({}), se fuerza inicio",
                        playerState.getPlayerId(), mulliganChecker.calculateMulliganCount());
                break;
            }

            playerState.returnHandToDeck();
            playerState.shuffle();
            playerState.drawCards(INITIAL_HAND_SIZE);
            mulligans++;
            playerState.incrementMulliganCount();

            boolean hasBasic = mulliganChecker.hasBasicPokemon(playerState.getHand());
            mulliganChecker.auditMulligan(gameId, playerState.getPlayerId(),
                    mulligans, playerState.getHand().size(), hasBasic);

            log.info("Jugador {} — mulligan #{}, nueva mano tiene Basic: {}",
                    playerState.getPlayerId(), mulligans, hasBasic);
        }

        return mulligans;
    }

    @Override
    public int applyMulliganBonus(UUID gameId, PlayerGameState player, int opponentMulliganCount) {
        int drawn = 0;
        for (int i = 0; i < opponentMulliganCount; i++) {
            if (player.drawOneCard() != null) {
                drawn++;
            }
        }
        if (drawn > 0) {
            eventStore.appendEvent(gameId, EventTypeEnum.CARD_DRAWN,
                    new MulliganBonusPayload(player.getPlayerId(), opponentMulliganCount, drawn));
            log.info("Jugador {} robó {} carta(s) bonus por {} mulligan(s) del oponente",
                    player.getPlayerId(), drawn, opponentMulliganCount);
        }
        return drawn;
    }

    @Override
    public void setupPrizeCards(PlayerGameState playerState) {
        playerState.setupPrizeCards(PRIZE_CARD_COUNT);
        log.info("Jugador {} — {} cartas de Premio colocadas",
                playerState.getPlayerId(), PRIZE_CARD_COUNT);
    }

    @Override
    public void placeActivePokemon(PlayerGameState playerState, PokemonCard pokemon) {
        validateBasicPokemon(pokemon);
        if (!playerState.getHand().contains(pokemon)) {
            throw new IllegalArgumentException(
                    "El Pokémon '" + pokemon.getName() + "' no está en la mano del jugador");
        }
        playerState.setActivePokemon(pokemon);
        log.info("Jugador {} — {} colocado como Pokémon Activo",
                playerState.getPlayerId(), pokemon.getName());
    }

    @Override
    public void placeBenchPokemon(PlayerGameState playerState, PokemonCard pokemon) {
        validateBasicPokemon(pokemon);
        if (!playerState.getHand().contains(pokemon)) {
            throw new IllegalArgumentException(
                    "El Pokémon '" + pokemon.getName() + "' no está en la mano del jugador");
        }
        boolean added = playerState.addToBench(pokemon);
        if (!added) {
            throw new IllegalArgumentException("La Banca está llena (máximo 5 Pokémon)");
        }
        log.info("Jugador {} — {} colocado en Banca", playerState.getPlayerId(), pokemon.getName());
    }

    @Override
    @Transactional
    public UUID determineStartingPlayer(UUID gameId, UUID player1Id, UUID player2Id) {
        CoinResultEnum flip = coinTossService.tossCoin(gameId);
        UUID firstPlayer = (flip == CoinResultEnum.HEADS) ? player1Id : player2Id;

        gameRepository.findById(gameId).ifPresent(game -> {
            game.setCurrentTurnPlayerId(firstPlayer);
            game.setGameState(GameStatusEnum.SETUP);
            gameRepository.save(game);
        });

        eventStore.appendEvent(gameId, EventTypeEnum.COIN_FLIPPED,
                new CoinTossPayload(flip.name(), firstPlayer));

        log.info("Game {} — coin toss {}: jugador {} va primero", gameId, flip, firstPlayer);
        return firstPlayer;
    }

    @Override
    public void configureInitialField(GameState state) {
        if (!(state instanceof SetupState setupState)) {
            log.warn("configureInitialField called on non-SetupState: {}", state.getClass().getSimpleName());
            return;
        }
        setupState.getAllPlayerStates().forEach((playerId, playerState) -> {
            setupPrizeCards(playerState);
            log.info("Campo inicial configurado para jugador {}", playerId);
        });
    }

    @Override
    public boolean isSetupComplete(GameState state) {
        if (!(state instanceof SetupState setupState)) {
            return false;
        }
        return setupState.bothPlayersConfirmed();
    }

    private void validateBasicPokemon(PokemonCard pokemon) {
        if (pokemon.getSuperType() != SuperTypeEnum.POKEMON
                || pokemon.getSubtype() != PokemonStage.BASIC) {
            throw new IllegalArgumentException(
                    "Solo se pueden colocar Pokémon Básicos al inicio. '"
                    + pokemon.getName() + "' no es Básico.");
        }
    }

    private record CoinTossPayload(String result, UUID firstPlayerId) {}

    private record MulliganBonusPayload(UUID playerId, int opponentMulligans, int bonusDrawn) {}
}
