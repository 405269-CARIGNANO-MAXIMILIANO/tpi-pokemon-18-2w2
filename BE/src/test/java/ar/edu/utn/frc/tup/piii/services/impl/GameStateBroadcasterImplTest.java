package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.response.GameStateResponseDto;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.entities.GameEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.repositories.GameRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.GameEngineService;
import ar.edu.utn.frc.tup.piii.services.GameStateMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GameStateBroadcasterImplTest {

    @Mock private SimpMessagingTemplate messagingTemplate;
    @Mock private GameEngineService gameEngineService;
    @Mock private GameRepository gameRepository;
    @Mock private PlayerRepository playerRepository;
    @Mock private GameStateMapper mapper;
    @Mock private GameState gameState;
    @Mock private GameStateResponseDto responseDto;

    @InjectMocks private GameStateBroadcasterImpl broadcaster;

    private UUID gameId;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        gameId = UUID.randomUUID();
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
    }

    private GameEntity createGameEntity() {
        GameEntity entity = new GameEntity();
        entity.setId(gameId);
        entity.setPlayer1Id(player1Id);
        entity.setPlayer2Id(player2Id);
        return entity;
    }

    private PlayerEntity createPlayerEntity(String username) {
        PlayerEntity p = new PlayerEntity();
        p.setUsername(username);
        return p;
    }

    @Test
    void broadcastState_GameNotFound_ShouldNotSendAnything() {
        when(gameRepository.findById(gameId)).thenReturn(Optional.empty());

        broadcaster.broadcastState(gameId);

        verifyNoInteractions(messagingTemplate);
    }

    @Test
    void broadcastState_Success_ShouldSendToBothPlayers() {
        GameEntity entity = createGameEntity();
        when(gameRepository.findById(gameId)).thenReturn(Optional.of(entity));
        when(gameEngineService.getGameState(gameId)).thenReturn(gameState);
        when(playerRepository.findById(player1Id)).thenReturn(Optional.of(createPlayerEntity("player1")));
        when(playerRepository.findById(player2Id)).thenReturn(Optional.of(createPlayerEntity("player2")));
        when(mapper.toView(any(), any(), any(), any())).thenReturn(responseDto);

        broadcaster.broadcastState(gameId);

        verify(messagingTemplate, times(2)).convertAndSendToUser(anyString(), anyString(), any());
    }

    @Test
    void broadcastState_GameEngineThrows_ShouldStillSend() {
        GameEntity entity = createGameEntity();
        when(gameRepository.findById(gameId)).thenReturn(Optional.of(entity));
        when(gameEngineService.getGameState(gameId)).thenThrow(new RuntimeException("Not found"));
        when(playerRepository.findById(player1Id)).thenReturn(Optional.of(createPlayerEntity("player1")));
        when(playerRepository.findById(player2Id)).thenReturn(Optional.of(createPlayerEntity("player2")));
        when(mapper.toView(any(), any(), any(), any())).thenReturn(responseDto);

        broadcaster.broadcastState(gameId);

        // state=null fallback — should still send null state
        verify(messagingTemplate, times(2)).convertAndSendToUser(anyString(), anyString(), any());
    }

    @Test
    void sendStateToPlayer_GameNotFound_ShouldNotSend() {
        when(gameRepository.findById(gameId)).thenReturn(Optional.empty());

        broadcaster.sendStateToPlayer(gameId, player1Id);

        verifyNoInteractions(messagingTemplate);
    }

    @Test
    void sendStateToPlayer_PlayerUsernameNotFound_ShouldNotSend() {
        GameEntity entity = createGameEntity();
        when(gameRepository.findById(gameId)).thenReturn(Optional.of(entity));
        when(gameEngineService.getGameState(gameId)).thenReturn(gameState);
        when(playerRepository.findById(player1Id)).thenReturn(Optional.empty());

        broadcaster.sendStateToPlayer(gameId, player1Id);

        verifyNoInteractions(messagingTemplate);
    }

    @Test
    void sendStateToPlayer_Success_ShouldSendToPlayer() {
        GameEntity entity = createGameEntity();
        when(gameRepository.findById(gameId)).thenReturn(Optional.of(entity));
        when(gameEngineService.getGameState(gameId)).thenReturn(gameState);
        when(playerRepository.findById(player1Id)).thenReturn(Optional.of(createPlayerEntity("player1")));
        when(mapper.toView(any(), any(), any(), any())).thenReturn(responseDto);

        broadcaster.sendStateToPlayer(gameId, player1Id);

        verify(messagingTemplate, times(1)).convertAndSendToUser(eq("player1"), anyString(), any());
    }

    @Test
    void sendError_PlayerFound_ShouldSendError() {
        when(playerRepository.findById(player1Id)).thenReturn(Optional.of(createPlayerEntity("player1")));

        broadcaster.sendError(player1Id, "Error message");

        verify(messagingTemplate).convertAndSendToUser(eq("player1"), anyString(), any());
    }

    @Test
    void sendError_PlayerNotFound_ShouldNotSend() {
        when(playerRepository.findById(player1Id)).thenReturn(Optional.empty());

        broadcaster.sendError(player1Id, "Error message");

        verifyNoInteractions(messagingTemplate);
    }
}
