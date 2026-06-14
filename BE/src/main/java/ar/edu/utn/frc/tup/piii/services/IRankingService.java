package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.response.RankingEntryDto;

import java.util.List;

public interface IRankingService {
    List<RankingEntryDto> getLeaderboard(int limit);
}
