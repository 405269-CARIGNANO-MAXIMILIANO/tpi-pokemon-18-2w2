package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.request.GameActionRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.response.GameActionResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerProfileResponseDto;
import ar.edu.utn.frc.tup.piii.engine.model.ActionResult;
import ar.edu.utn.frc.tup.piii.exception.NotYourTurnException;
import ar.edu.utn.frc.tup.piii.services.GameActionService;
import ar.edu.utn.frc.tup.piii.services.GameEngineService;
import ar.edu.utn.frc.tup.piii.services.PlayerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class GameActionServiceImpl implements GameActionService {

    private final GameEngineService gameEngineService;
    private final PlayerService playerService;

    @Override
    public GameActionResponseDto processAction(UUID gameId, String username, GameActionRequestDto request) {
        PlayerProfileResponseDto profile = playerService.getPlayerProfile(username);
        UUID playerId = profile.id();

        log.info("REST action — game={} player={} type={}", gameId, playerId, request.type());

        try {
            ActionResult result = gameEngineService.executeAction(gameId, playerId, request.type());
            if (!result.isSuccess()) {
                log.warn("Acción rechazada — game={} player={} type={} motivo={}",
                        gameId, playerId, request.type(), result.getMessage());
            }
            return new GameActionResponseDto(
                    UUID.randomUUID(),
                    gameId,
                    request.type(),
                    result.isSuccess(),
                    result.getMessage(),
                    result.getNextPhase(),
                    Instant.now().toString()
            );
        } catch (IllegalStateException ex) {
            log.warn("Acción fuera de turno — game={} player={} type={} motivo={}",
                    gameId, playerId, request.type(), ex.getMessage());
            throw new NotYourTurnException(ex.getMessage());
        }
    }
}
