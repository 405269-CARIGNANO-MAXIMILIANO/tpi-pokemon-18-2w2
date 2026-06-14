package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.response.RankingEntryDto;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.RankingService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RankingServiceImpl implements RankingService {

    private final PlayerRepository playerRepository;

    @Override
    public List<RankingEntryDto> getLeaderboard(int limit) {
        var players = playerRepository.findAllByOrderByEloDesc(PageRequest.of(0, limit));
        List<RankingEntryDto> result = new ArrayList<>();
        for (int i = 0; i < players.size(); i++) {
            var p = players.get(i);
            result.add(new RankingEntryDto(
                    i + 1,
                    p.getId(),
                    p.getUsername(),
                    p.getAvatarUrl(),
                    p.getElo(),
                    toRankName(p.getElo()),
                    0,
                    0
            ));
        }
        return result;
    }

    private String toRankName(int elo) {
        if (elo >= 2000) return "Diamond";
        if (elo >= 1500) return "Platinum";
        if (elo >= 1000) return "Gold";
        if (elo >= 500)  return "Silver";
        return "Bronze";
    }
}
