package ar.edu.utn.frc.tup.piii.dtos.response;

import java.util.UUID;

/**
 * Result of a matchmaking poll/join.
 *
 * <ul>
 *   <li>{@code WAITING} — the player is queued, waiting for an opponent ({@code gameId} null).</li>
 *   <li>{@code MATCHED} — an opponent was found; {@code gameId} is the PvP battle to join.</li>
 *   <li>{@code NONE}    — the player is neither queued nor matched.</li>
 * </ul>
 */
public record MatchmakingStatusDto(String status, UUID gameId, String opponentName) {

    public static MatchmakingStatusDto waiting() {
        return new MatchmakingStatusDto("WAITING", null, null);
    }

    public static MatchmakingStatusDto matched(UUID gameId, String opponentName) {
        return new MatchmakingStatusDto("MATCHED", gameId, opponentName);
    }

    public static MatchmakingStatusDto none() {
        return new MatchmakingStatusDto("NONE", null, null);
    }
}
