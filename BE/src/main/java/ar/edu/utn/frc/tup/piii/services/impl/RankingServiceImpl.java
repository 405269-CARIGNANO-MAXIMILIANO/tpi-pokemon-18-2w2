package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.response.RankingEntryDto;
import ar.edu.utn.frc.tup.piii.services.IRankingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RankingServiceImpl implements IRankingService {

    @Override
    public List<RankingEntryDto> getLeaderboard(int limit) {
        // TODO: implementar en PTCG-105 (RankingController)
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
