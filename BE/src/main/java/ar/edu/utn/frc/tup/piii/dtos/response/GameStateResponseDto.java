package ar.edu.utn.frc.tup.piii.dtos.response;

import java.util.UUID;

/**
 * Per-player view of the game state broadcast over WebSocket.
 *
 * <p>This DTO is rendered independently for each player: {@code myPlayer} always belongs to the
 * recipient (full hand visible) while {@code opponent} is redacted — opponent hand, deck order and
 * prize card identities are never included, only their counts.</p>
 */
public record GameStateResponseDto(
        UUID gameId,
        String gameStatus,
        String currentPhase,
        UUID currentPlayerId,
        int turnNumber,
        PlayerViewDto myPlayer,
        OpponentViewDto opponent,
        UUID winner,
        GameEventDto lastEvent,
        boolean isSolo
) {
}
