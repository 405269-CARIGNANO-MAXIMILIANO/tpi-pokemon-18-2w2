package ar.edu.utn.frc.tup.piii.services.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class WebSocketSessionManagerImplTest {

    private WebSocketSessionManagerImpl manager;
    private UUID gameId;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        manager = new WebSocketSessionManagerImpl();
        gameId = UUID.randomUUID();
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
    }

    @Test
    void register_ShouldTrackSessionAndPlayer() {
        manager.register("session1", gameId, player1Id);

        assertTrue(manager.isConnected(gameId, player1Id));
    }

    @Test
    void register_NullSessionId_ShouldBeNoOp() {
        manager.register(null, gameId, player1Id);
        assertFalse(manager.isConnected(gameId, player1Id));
    }

    @Test
    void register_NullGameId_ShouldBeNoOp() {
        // ConcurrentHashMap doesn't allow null keys; register with null gameId should not crash
        // and the gameId bucket should remain empty
        assertDoesNotThrow(() -> manager.register("session1", null, player1Id));
        assertTrue(manager.getActivePlayers(gameId).isEmpty());
    }

    @Test
    void register_NullPlayerId_ShouldBeNoOp() {
        manager.register("session1", gameId, null);
        assertTrue(manager.getActivePlayers(gameId).isEmpty());
    }

    @Test
    void register_MultiplePlayers_ShouldTrackAll() {
        manager.register("session1", gameId, player1Id);
        manager.register("session2", gameId, player2Id);

        Set<UUID> players = manager.getActivePlayers(gameId);
        assertEquals(2, players.size());
        assertTrue(players.contains(player1Id));
        assertTrue(players.contains(player2Id));
    }

    @Test
    void unregister_ShouldRemovePlayer() {
        manager.register("session1", gameId, player1Id);
        manager.unregister("session1");

        assertFalse(manager.isConnected(gameId, player1Id));
    }

    @Test
    void unregister_LastPlayer_ShouldRemoveGameEntry() {
        manager.register("session1", gameId, player1Id);
        manager.unregister("session1");

        assertTrue(manager.getActivePlayers(gameId).isEmpty());
    }

    @Test
    void unregister_UnknownSession_ShouldBeNoOp() {
        // Should not throw
        assertDoesNotThrow(() -> manager.unregister("nonexistent"));
    }

    @Test
    void unregister_OneOfTwoPlayers_ShouldKeepOther() {
        manager.register("session1", gameId, player1Id);
        manager.register("session2", gameId, player2Id);
        manager.unregister("session1");

        assertFalse(manager.isConnected(gameId, player1Id));
        assertTrue(manager.isConnected(gameId, player2Id));
    }

    @Test
    void isConnected_UnknownGame_ShouldReturnFalse() {
        assertFalse(manager.isConnected(UUID.randomUUID(), player1Id));
    }

    @Test
    void isConnected_UnregisteredPlayer_ShouldReturnFalse() {
        manager.register("session1", gameId, player1Id);
        assertFalse(manager.isConnected(gameId, player2Id));
    }

    @Test
    void getActivePlayers_NoPlayers_ShouldReturnEmptySet() {
        assertTrue(manager.getActivePlayers(UUID.randomUUID()).isEmpty());
    }
}
