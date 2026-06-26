package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.response.StateSnapshotResponseDto;
import ar.edu.utn.frc.tup.piii.entities.StateSnapshotEntity;
import ar.edu.utn.frc.tup.piii.repositories.StateSnapshotJpaRepository;
import ar.edu.utn.frc.tup.piii.services.EventStoreService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StateSnapshotServiceImplTest {

    @Mock
    private StateSnapshotJpaRepository repository;

    @Mock
    private EventStoreService eventStore;

    private ObjectMapper objectMapper;

    @InjectMocks
    private StateSnapshotServiceImpl service;

    @BeforeEach
    void setUp() {

        objectMapper = new ObjectMapper();

        service = new StateSnapshotServiceImpl(
                repository,
                objectMapper,
                eventStore
        );

        ReflectionTestUtils.setField(
                service,
                "snapshotFrequency",
                10
        );
    }

    @Test
    void saveSnapshotShouldPersistEntity() {

        UUID gameId = UUID.randomUUID();

        ObjectNode state = objectMapper.createObjectNode();
        state.put("turn", 5);

        StateSnapshotEntity saved = new StateSnapshotEntity();
        saved.setId(UUID.randomUUID());
        saved.setGameId(gameId);
        saved.setSequenceNumber(7);
        saved.setVersion(1);
        saved.setCreatedAt(LocalDateTime.now());
        saved.setStateData("{\"turn\":5}");

        when(repository.save(any(StateSnapshotEntity.class)))
                .thenReturn(saved);

        StateSnapshotResponseDto dto =
                service.saveSnapshot(gameId, state, 7);

        assertNotNull(dto);
        assertEquals(gameId, dto.getGameId());
        assertEquals(7, dto.getSequenceNumber());
        assertEquals(1, dto.getVersion());
        assertEquals(5, dto.getGameState().get("turn").asInt());

        ArgumentCaptor<StateSnapshotEntity> captor =
                ArgumentCaptor.forClass(StateSnapshotEntity.class);

        verify(repository).save(captor.capture());

        StateSnapshotEntity entity = captor.getValue();

        assertEquals(gameId, entity.getGameId());
        assertEquals(7, entity.getSequenceNumber());
        assertEquals(1, entity.getVersion());
        assertTrue(entity.getStateData().contains("turn"));
    }

    @Test
    void getLatestSnapshotShouldReturnDto() {

        UUID gameId = UUID.randomUUID();

        StateSnapshotEntity entity = new StateSnapshotEntity();
        entity.setId(UUID.randomUUID());
        entity.setGameId(gameId);
        entity.setSequenceNumber(11);
        entity.setVersion(1);
        entity.setCreatedAt(LocalDateTime.now());
        entity.setStateData("{\"phase\":\"DRAW\"}");

        when(repository.findLatestByGameId(gameId))
                .thenReturn(Optional.of(entity));

        Optional<StateSnapshotResponseDto> result =
                service.getLatestSnapshot(gameId);

        assertTrue(result.isPresent());

        StateSnapshotResponseDto dto = result.get();

        assertEquals(gameId, dto.getGameId());
        assertEquals(11, dto.getSequenceNumber());
        assertEquals("DRAW",
                dto.getGameState().get("phase").asText());

        verify(repository).findLatestByGameId(gameId);
    }

    @Test
    void getLatestSnapshotShouldReturnEmptyOptional() {

        UUID gameId = UUID.randomUUID();

        when(repository.findLatestByGameId(gameId))
                .thenReturn(Optional.empty());

        Optional<StateSnapshotResponseDto> result =
                service.getLatestSnapshot(gameId);

        assertTrue(result.isEmpty());

        verify(repository).findLatestByGameId(gameId);
    }

    @Test
    void getSnapshotsSinceShouldMapEntities() {

        UUID gameId = UUID.randomUUID();

        StateSnapshotEntity first = new StateSnapshotEntity();
        first.setId(UUID.randomUUID());
        first.setGameId(gameId);
        first.setSequenceNumber(5);
        first.setVersion(1);
        first.setCreatedAt(LocalDateTime.now());
        first.setStateData("{\"a\":1}");

        StateSnapshotEntity second = new StateSnapshotEntity();
        second.setId(UUID.randomUUID());
        second.setGameId(gameId);
        second.setSequenceNumber(6);
        second.setVersion(1);
        second.setCreatedAt(LocalDateTime.now());
        second.setStateData("{\"b\":2}");

        when(repository.findByGameIdAndSequenceNumberGreaterThan(
                gameId,
                4
        )).thenReturn(List.of(first, second));

        List<StateSnapshotResponseDto> result =
                service.getSnapshotsSince(gameId, 4);

        assertEquals(2, result.size());

        assertEquals(5, result.get(0).getSequenceNumber());
        assertEquals(6, result.get(1).getSequenceNumber());

        assertEquals(
                1,
                result.get(0).getGameState().get("a").asInt()
        );

        assertEquals(
                2,
                result.get(1).getGameState().get("b").asInt()
        );

        verify(repository)
                .findByGameIdAndSequenceNumberGreaterThan(
                        gameId,
                        4
                );
    }

    @Test
    void deleteOldSnapshotsShouldDelegateToRepository() {

        UUID gameId = UUID.randomUUID();

        when(repository.deleteOldSnapshots(gameId, 20))
                .thenReturn(8);

        int deleted = service.deleteOldSnapshots(gameId, 20);

        assertEquals(8, deleted);

        verify(repository)
                .deleteOldSnapshots(gameId, 20);
    }

    @Test
    void onActionCompletedShouldNotCreateSnapshotWhenFrequencyIsNotReached() {

        UUID gameId = UUID.randomUUID();

        when(eventStore.getLastSequenceNumber(gameId))
                .thenReturn(7);

        service.onActionCompleted(gameId, new DummyState("Ash"));

        verify(eventStore).getLastSequenceNumber(gameId);

        verify(repository, never())
                .save(any());

        verify(repository, never())
                .deleteOldSnapshots(any(), anyInt());
    }

    @Test
    void onActionCompletedShouldCreateSnapshotWhenFrequencyIsReached() {

        UUID gameId = UUID.randomUUID();

        when(eventStore.getLastSequenceNumber(gameId))
                .thenReturn(10);

        StateSnapshotEntity saved = new StateSnapshotEntity();
        saved.setId(UUID.randomUUID());
        saved.setGameId(gameId);
        saved.setSequenceNumber(10);
        saved.setVersion(1);
        saved.setCreatedAt(LocalDateTime.now());
        saved.setStateData("{\"name\":\"Ash\"}");

        when(repository.save(any()))
                .thenReturn(saved);

        when(repository.deleteOldSnapshots(gameId, 20))
                .thenReturn(0);

        service.onActionCompleted(gameId, new DummyState("Ash"));

        verify(repository).save(any(StateSnapshotEntity.class));

        verify(repository)
                .deleteOldSnapshots(gameId, 20);
    }

    @Test
    void onPhaseTransitionShouldAlwaysCreateSnapshot() {

        UUID gameId = UUID.randomUUID();

        when(eventStore.getLastSequenceNumber(gameId))
                .thenReturn(33);

        StateSnapshotEntity saved = new StateSnapshotEntity();
        saved.setId(UUID.randomUUID());
        saved.setGameId(gameId);
        saved.setSequenceNumber(33);
        saved.setVersion(1);
        saved.setCreatedAt(LocalDateTime.now());
        saved.setStateData("{\"phase\":\"DRAW\"}");

        when(repository.save(any()))
                .thenReturn(saved);

        service.onPhaseTransition(
                gameId,
                new DummyState("Misty"),
                "DRAW"
        );

        verify(repository).save(any());

        verify(repository)
                .deleteOldSnapshots(gameId, 20);
    }

    @Test
    void cleanOldSnapshotsShouldKeepTwiceSnapshotFrequency() {

        UUID gameId = UUID.randomUUID();

        when(repository.deleteOldSnapshots(gameId, 20))
                .thenReturn(5);

        service.cleanOldSnapshots(gameId);

        verify(repository)
                .deleteOldSnapshots(gameId, 20);
    }

    @Test
    void saveSnapshotShouldStoreCorrectSequenceNumber() {

        UUID gameId = UUID.randomUUID();

        ObjectNode node = objectMapper.createObjectNode();
        node.put("hp", 90);

        StateSnapshotEntity entity = new StateSnapshotEntity();
        entity.setId(UUID.randomUUID());
        entity.setGameId(gameId);
        entity.setSequenceNumber(99);
        entity.setVersion(1);
        entity.setCreatedAt(LocalDateTime.now());
        entity.setStateData("{\"hp\":90}");

        when(repository.save(any()))
                .thenReturn(entity);

        service.saveSnapshot(gameId, node, 99);

        ArgumentCaptor<StateSnapshotEntity> captor =
                ArgumentCaptor.forClass(StateSnapshotEntity.class);

        verify(repository).save(captor.capture());

        StateSnapshotEntity saved = captor.getValue();

        assertEquals(gameId, saved.getGameId());
        assertEquals(99, saved.getSequenceNumber());
        assertEquals(1, saved.getVersion());
        assertNotNull(saved.getCreatedAt());
    }

    /**
     * Objeto simple para convertir a JsonNode mediante ObjectMapper.
     */
    private static class DummyState {

        public String name;

        DummyState(String name) {
            this.name = name;
        }
    }
}
