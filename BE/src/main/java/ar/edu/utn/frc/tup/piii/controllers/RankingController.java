package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.common.ApiResponse;
import ar.edu.utn.frc.tup.piii.dtos.response.RankingEntryDto;
import ar.edu.utn.frc.tup.piii.services.RankingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/ranking")
@RequiredArgsConstructor
@Tag(name = "Ranking", description = "Global leaderboard by ELO")
public class RankingController {

    private final RankingService rankingService;

    @Operation(summary = "Get top players leaderboard")
    @GetMapping
    public ResponseEntity<ApiResponse<List<RankingEntryDto>>> getLeaderboard(
            @Parameter(description = "Number of players to return (max 100)")
            @RequestParam(defaultValue = "10") int limit) {
        int safeLimit = Math.min(limit, 100);
        return ResponseEntity.ok(ApiResponse.of(rankingService.getLeaderboard(safeLimit)));
    }
}
