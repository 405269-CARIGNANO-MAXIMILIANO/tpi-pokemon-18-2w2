package ar.edu.utn.frc.tup.piii.dtos.response;

import java.util.Map;

/**
 * A single game event surfaced to the clients alongside a state update
 * (turn start, knockout, prize card taken, special condition applied, game end, ...).
 *
 * @param type    machine-readable event type (see {@code EventTypeEnum})
 * @param message human-readable description for the in-game log
 * @param payload optional extra data (e.g. {@code playerId}, {@code pokemonId})
 */
public record GameEventDto(
        String type,
        String message,
        Map<String, Object> payload
) {
    public static GameEventDto of(String type, String message) {
        return new GameEventDto(type, message, Map.of());
    }
}
