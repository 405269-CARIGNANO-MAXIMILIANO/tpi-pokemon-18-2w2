package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.response.RankingEntryDto;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RankingServiceImplTest {

    @Mock
    private PlayerRepository playerRepository;

    @InjectMocks
    private RankingServiceImpl service;

    private PlayerEntity player(UUID id, String username, String avatar, int elo) {
        return PlayerEntity.builder()
                .id(id)
                .username(username)
                .avatarUrl(avatar)
                .elo(elo)
                .build();
    }

    @BeforeEach
    void setUp() {
        reset(playerRepository);
    }

    @Test
    void getLeaderboardShouldReturnEmptyList() {

        when(playerRepository.findAllByOrderByEloDesc(any(Pageable.class)))
                .thenReturn(List.of());

        List<RankingEntryDto> result = service.getLeaderboard(10);

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(playerRepository).findAllByOrderByEloDesc(any(Pageable.class));
    }

    @Test
    void getLeaderboardShouldMapSinglePlayer() {

        UUID id = UUID.randomUUID();

        PlayerEntity player = player(id, "Ash", "ash.png", 1200);

        when(playerRepository.findAllByOrderByEloDesc(any(Pageable.class)))
                .thenReturn(List.of(player));

        List<RankingEntryDto> result = service.getLeaderboard(1);

        assertEquals(1, result.size());

        RankingEntryDto dto = result.get(0);

        assertEquals(1, dto.position());
        assertEquals(id, dto.playerId());
        assertEquals("Ash", dto.username());
        assertEquals("ash.png", dto.avatarUrl());
        assertEquals(1200, dto.elo());
        assertEquals("Gold", dto.rankName());
        assertEquals(0, dto.wins());
        assertEquals(0, dto.losses());

        verify(playerRepository).findAllByOrderByEloDesc(any(Pageable.class));
    }

    @Test
    void getLeaderboardShouldAssignSequentialPositions() {

        PlayerEntity p1 = player(UUID.randomUUID(), "A", "a.png", 2200);
        PlayerEntity p2 = player(UUID.randomUUID(), "B", "b.png", 1600);
        PlayerEntity p3 = player(UUID.randomUUID(), "C", "c.png", 900);

        when(playerRepository.findAllByOrderByEloDesc(any(Pageable.class)))
                .thenReturn(List.of(p1, p2, p3));

        List<RankingEntryDto> result = service.getLeaderboard(3);

        assertEquals(3, result.size());

        assertEquals(1, result.get(0).position());
        assertEquals(2, result.get(1).position());
        assertEquals(3, result.get(2).position());
    }

    @Test
    void getLeaderboardShouldAssignBronzeRank() {

        PlayerEntity player = player(UUID.randomUUID(), "Bronze", "", 499);

        when(playerRepository.findAllByOrderByEloDesc(any(Pageable.class)))
                .thenReturn(List.of(player));

        assertEquals(
                "Bronze",
                service.getLeaderboard(1).get(0).rankName()
        );
    }

    @Test
    void getLeaderboardShouldAssignSilverRank() {

        PlayerEntity player = player(UUID.randomUUID(), "Silver", "", 500);

        when(playerRepository.findAllByOrderByEloDesc(any(Pageable.class)))
                .thenReturn(List.of(player));

        assertEquals(
                "Silver",
                service.getLeaderboard(1).get(0).rankName()
        );
    }

    @Test
    void getLeaderboardShouldAssignGoldRank() {

        PlayerEntity player = player(UUID.randomUUID(), "Gold", "", 1000);

        when(playerRepository.findAllByOrderByEloDesc(any(Pageable.class)))
                .thenReturn(List.of(player));

        assertEquals(
                "Gold",
                service.getLeaderboard(1).get(0).rankName()
        );
    }

    @Test
    void getLeaderboardShouldAssignPlatinumRank() {

        PlayerEntity player = player(UUID.randomUUID(), "Plat", "", 1500);

        when(playerRepository.findAllByOrderByEloDesc(any(Pageable.class)))
                .thenReturn(List.of(player));

        assertEquals(
                "Platinum",
                service.getLeaderboard(1).get(0).rankName()
        );
    }

    @Test
    void getLeaderboardShouldAssignDiamondRank() {

        PlayerEntity player = player(UUID.randomUUID(), "Diamond", "", 2000);

        when(playerRepository.findAllByOrderByEloDesc(any(Pageable.class)))
                .thenReturn(List.of(player));

        assertEquals(
                "Diamond",
                service.getLeaderboard(1).get(0).rankName()
        );
    }

    @Test
    void getLeaderboardShouldUseRequestedLimit() {

        when(playerRepository.findAllByOrderByEloDesc(any(Pageable.class)))
                .thenReturn(List.of());

        service.getLeaderboard(25);

        ArgumentCaptor<Pageable> captor =
                ArgumentCaptor.forClass(Pageable.class);

        verify(playerRepository)
                .findAllByOrderByEloDesc(captor.capture());

        Pageable pageable = captor.getValue();

        assertEquals(0, pageable.getPageNumber());
        assertEquals(25, pageable.getPageSize());
    }
}