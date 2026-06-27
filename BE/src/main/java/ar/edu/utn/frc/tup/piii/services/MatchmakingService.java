package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.response.MatchmakingStatusDto;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.GameEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.repositories.GameRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Auto-queue PvP matchmaking.
 *
 * <p>A player joins with a chosen deck; if another player is already waiting they are paired
 * immediately and a PvP game is bootstrapped, otherwise the player is placed in the queue. The
 * player who triggers the match learns the {@code gameId} from the join response; the player who
 * was waiting picks it up by polling {@link #status}.</p>
 *
 * <p>The queue is in-memory and holds a single 1v1 waiting slot — enough for the auto-queue model
 * (no rooms/codes). All mutations of the waiting slot are guarded by {@link #lock}.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MatchmakingService {

    private final DeckRepository deckRepository;
    private final PlayerRepository playerRepository;
    private final GameRepository gameRepository;
    private final GameBootstrapService gameBootstrapService;

    private record Waiting(UUID playerId, DeckEntity deck) {}

    /** Guards the single waiting slot so two simultaneous joins can't both enqueue. */
    private final Object lock = new Object();
    /** The player currently waiting for an opponent, or {@code null} if none. */
    private Waiting waiting;
    /** Games created for a waiting player, awaiting pickup via {@link #status}. */
    private final Map<UUID, UUID> matchedGames = new ConcurrentHashMap<>();

    /**
     * Joins the matchmaking queue with the given deck. Returns MATCHED (with the game to join) if
     * an opponent was waiting, otherwise WAITING.
     */
    public MatchmakingStatusDto join(UUID playerId, UUID deckId) {
        // Already in an unfinished PvP match (e.g. re-logged in mid-game) → reconnect, don't re-queue.
        UUID ongoing = findOngoingPvpGame(playerId);
        if (ongoing != null) {
            return MatchmakingStatusDto.matched(ongoing, null);
        }

        DeckEntity deck = validateDeck(playerId, deckId);

        synchronized (lock) {
            // Already paired by an opponent's join while this call was in flight.
            UUID pending = matchedGames.remove(playerId);
            if (pending != null) {
                return MatchmakingStatusDto.matched(pending, null);
            }

            // No opponent (or re-joining as the same waiting player) → wait.
            if (waiting == null || waiting.playerId().equals(playerId)) {
                waiting = new Waiting(playerId, deck);
                log.info("Matchmaking — jugador {} en cola, esperando oponente", playerId);
                return MatchmakingStatusDto.waiting();
            }

            // Pair with the waiting player and create the PvP game.
            Waiting opponent = waiting;
            waiting = null;
            UUID gameId = gameBootstrapService.startPvpGame(
                    opponent.playerId(), opponent.deck(), playerId, deck);

            // The waiting player picks up the gameId on their next status poll.
            matchedGames.put(opponent.playerId(), gameId);
            log.info("Matchmaking — partida PvP {} creada: {} vs {}",
                    gameId, opponent.playerId(), playerId);
            return MatchmakingStatusDto.matched(gameId, usernameOf(opponent.playerId()));
        }
    }

    /**
     * Polls the player's matchmaking state. Returns MATCHED once an opponent paired with them
     * (consuming the result), WAITING while queued, or NONE otherwise.
     */
    public MatchmakingStatusDto status(UUID playerId) {
        UUID gameId = matchedGames.remove(playerId);
        if (gameId != null) {
            return MatchmakingStatusDto.matched(gameId, null);
        }
        // Fallback: an opponent may have paired with us without us consuming the in-memory result.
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

    /**
     * Id of an unfinished PvP game the player is part of (WAITING/SETUP/ACTIVE), or {@code null}.
     * Solo games (vs the AI opponent) are ignored so a stale solo session never blocks matchmaking.
     */
    private UUID findOngoingPvpGame(UUID playerId) {
        return gameRepository.findOngoingGamesByPlayer(playerId).stream()
                .filter(g -> !GameBootstrapService.AI_OPPONENT_ID.equals(g.getPlayer2Id())
                        && !GameBootstrapService.AI_OPPONENT_ID.equals(g.getPlayer1Id()))
                .map(GameEntity::getId)
                .findFirst()
                .orElse(null);
    }

    /** Removes the player from the queue (and discards any pending match). */
    public void cancel(UUID playerId) {
        synchronized (lock) {
            if (waiting != null && waiting.playerId().equals(playerId)) {
                waiting = null;
                log.info("Matchmaking — jugador {} canceló la búsqueda", playerId);
            }
        }
        matchedGames.remove(playerId);
    }

    /**
     * Validates the deck belongs to the player and is battle-valid. Versus is reachable from the
     * open RANDOM mode, so no level gate is applied here (unlike solo's {@code selectDeckForBattle}).
     */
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
