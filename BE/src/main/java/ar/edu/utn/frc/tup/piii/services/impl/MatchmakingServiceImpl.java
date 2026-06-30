package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.response.MatchmakingStatusDto;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.GameEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.repositories.GameRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.GameBootstrapService;
import ar.edu.utn.frc.tup.piii.services.MatchmakingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
@Slf4j
public class MatchmakingServiceImpl implements MatchmakingService {

    private final DeckRepository deckRepository;
    private final PlayerRepository playerRepository;
    private final GameRepository gameRepository;
    private final GameBootstrapService gameBootstrapService;

    private record Waiting(UUID playerId, DeckEntity deck) {}

    private final Object lock = new Object();
    private Waiting waiting;
    private final Map<UUID, UUID> matchedGames = new ConcurrentHashMap<>();

    @Override
    public MatchmakingStatusDto join(UUID playerId, UUID deckId) {
        UUID ongoing = findOngoingPvpGame(playerId);
        if (ongoing != null) {
            return MatchmakingStatusDto.matched(ongoing, null);
        }

        DeckEntity deck = validateDeck(playerId, deckId);

        synchronized (lock) {
            UUID pending = matchedGames.remove(playerId);
            if (pending != null) {
                return MatchmakingStatusDto.matched(pending, null);
            }

            if (waiting == null || waiting.playerId().equals(playerId)) {
                waiting = new Waiting(playerId, deck);
                log.info("Matchmaking — jugador {} en cola, esperando oponente", playerId);
                return MatchmakingStatusDto.waiting();
            }

            Waiting opponent = waiting;
            waiting = null;
            UUID gameId = gameBootstrapService.startPvpGame(
                    opponent.playerId(), opponent.deck(), playerId, deck);

            matchedGames.put(opponent.playerId(), gameId);
            log.info("Matchmaking — partida PvP {} creada: {} vs {}",
                    gameId, opponent.playerId(), playerId);
            return MatchmakingStatusDto.matched(gameId, usernameOf(opponent.playerId()));
        }
    }

    @Override
    public MatchmakingStatusDto status(UUID playerId) {
        UUID gameId = matchedGames.remove(playerId);
        if (gameId != null) {
            return MatchmakingStatusDto.matched(gameId, null);
        }
        UUID ongoing = findOngoingPvpGame(playerId);
        if (ongoing != null) {
            return MatchmakingStatusDto.matched(ongoing, null);
        }
        synchronized (lock) {
            if (waiting != null && waiting.playerId().equals(playerId)) {
                return MatchmakingStatusDto.waiting();
            }
        }
        return MatchmakingStatusDto.none();
    }

    @Override
    public void cancel(UUID playerId) {
        synchronized (lock) {
            if (waiting != null && waiting.playerId().equals(playerId)) {
                waiting = null;
                log.info("Matchmaking — jugador {} canceló la búsqueda", playerId);
            }
        }
        matchedGames.remove(playerId);
    }

    private UUID findOngoingPvpGame(UUID playerId) {
        return gameRepository.findOngoingGamesByPlayer(playerId).stream()
                .filter(g -> !GameBootstrapService.AI_OPPONENT_ID.equals(g.getPlayer2Id())
                        && !GameBootstrapService.AI_OPPONENT_ID.equals(g.getPlayer1Id()))
                .map(GameEntity::getId)
                .findFirst()
                .orElse(null);
    }

    private DeckEntity validateDeck(UUID playerId, UUID deckId) {
        DeckEntity deck = deckRepository.findById(deckId)
                .orElseThrow(() -> new IllegalArgumentException("Mazo no encontrado: " + deckId));
        if (!deck.getPlayerId().equals(playerId)) {
            throw new IllegalArgumentException("El mazo no pertenece al jugador");
        }
        if (!deck.isValid()) {
            throw new IllegalArgumentException(
                    "El mazo '" + deck.getName() + "' no es válido (is_valid=false).");
        }
        return deck;
    }

    private String usernameOf(UUID playerId) {
        return playerRepository.findById(playerId)
                .map(PlayerEntity::getUsername)
                .orElse(null);
    }
}
