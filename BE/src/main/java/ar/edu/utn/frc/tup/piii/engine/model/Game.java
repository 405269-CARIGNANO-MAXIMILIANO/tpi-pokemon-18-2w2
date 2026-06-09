package ar.edu.utn.frc.tup.piii.engine.model;

import ar.edu.utn.frc.tup.piii.engine.model.card.TrainerCard;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.turn.TurnPhase;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;

import java.util.*;

public class Game {

    private final UUID gameId;
    private final Map<UUID, PlayerEntity> players;
    private UUID currentTurnPlayerId;
    private TurnPhase turnPhase;
    private Integer turnNumber;
    private GameState gameState;
    private UUID winnerId;
    private final List<String> battleLog;
    private TrainerCard stadiumCard;

    public Game(UUID gameId, Map<UUID, PlayerEntity> players, UUID currentTurnPlayerId,
                TurnPhase turnPhase, GameState gameState) {
        Objects.requireNonNull(gameId, "gameId must not be null");
        Objects.requireNonNull(players, "players must not be null");
        Objects.requireNonNull(currentTurnPlayerId, "currentTurnPlayerId must not be null");
        Objects.requireNonNull(turnPhase, "turnPhase must not be null");
        Objects.requireNonNull(gameState, "gameState must not be null");
        this.gameId = gameId;
        this.players = new HashMap<>(players);
        this.currentTurnPlayerId = currentTurnPlayerId;
        this.turnPhase = turnPhase;
        this.turnNumber = 1;
        this.gameState = gameState;
        this.battleLog = new ArrayList<>();
    }

    public PlayerEntity getCurrentPlayer() {
        return players.get(currentTurnPlayerId);
    }

    public PlayerEntity getOpponentPlayer() {
        return players.entrySet().stream()
                .filter(e -> !e.getKey().equals(currentTurnPlayerId))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Opponent player not found"));
    }

    public void switchTurn() {
        currentTurnPlayerId = players.keySet().stream()
                .filter(id -> !id.equals(currentTurnPlayerId))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Cannot switch turn: opponent not found"));
        turnNumber++;
    }

    public void endGame(UUID winnerId) {
        this.winnerId = winnerId;
    }

    public void addToBattleLog(String action) {
        Objects.requireNonNull(action, "action must not be null");
        battleLog.add(action);
    }

    public UUID getGameId() { return gameId; }

    public Map<UUID, PlayerEntity> getPlayers() { return Collections.unmodifiableMap(players); }

    public UUID getCurrentTurnPlayerId() { return currentTurnPlayerId; }

    public TurnPhase getTurnPhase() { return turnPhase; }

    public void setTurnPhase(TurnPhase turnPhase) {
        this.turnPhase = Objects.requireNonNull(turnPhase, "turnPhase must not be null");
    }

    public Integer getTurnNumber() { return turnNumber; }

    public GameState getGameState() { return gameState; }

    public void setGameState(GameState gameState) {
        this.gameState = Objects.requireNonNull(gameState, "gameState must not be null");
    }

    public UUID getWinnerId() { return winnerId; }

    public List<String> getBattleLog() { return Collections.unmodifiableList(battleLog); }

    public TrainerCard getStadiumCard() { return stadiumCard; }

    public void setStadiumCard(TrainerCard stadiumCard) { this.stadiumCard = stadiumCard; }
}
