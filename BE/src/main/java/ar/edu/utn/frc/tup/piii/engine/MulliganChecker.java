package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.enums.EventTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.SuperTypeEnum;
import ar.edu.utn.frc.tup.piii.services.EventStoreService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Detects when a player's initial hand has no Basic Pokemon and manages mulligan logic.
 * Card shuffling and drawing are delegated to GameEngineService (see processMulligan).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class MulliganChecker {

    static final int MAX_MULLIGANS = 10;

    private final EventStoreService eventStore;

    public boolean hasBasicPokemon(List<Card> hand) {
        return hand.stream()
                .filter(card -> card.getSuperType() == SuperTypeEnum.POKEMON)
                .map(card -> (PokemonCard) card)
                .anyMatch(pokemon -> pokemon.getSubtype() == PokemonStage.BASIC);
    }

    /**
     * Returns the configured mulligan limit. Once a player performs this many
     * consecutive mulligans the calling service should enforce a penalty or force-start.
     */
    public int calculateMulliganCount() {
        return MAX_MULLIGANS;
    }

    /**
     * Signals how many bonus cards the opponent is entitled to draw.
     * Actual drawing is the caller's responsibility (GameEngineService).
     *
     * @param mulliganCount number of mulligans the affected player has performed
     * @return empty list — one card per mulligan must be drawn by the caller
     */
    public List<Card> opponentBonusCards(int mulliganCount) {
        if (mulliganCount < 0) {
            throw new IllegalArgumentException("mulliganCount must be >= 0, got: " + mulliganCount);
        }
        return Collections.emptyList();
    }

    public boolean isMulliganRequired(List<Card> hand) {
        return !hasBasicPokemon(hand);
    }

    public boolean hasExceededLimit(int mulliganCount) {
        return mulliganCount >= MAX_MULLIGANS;
    }

    /**
     * Appends a MULLIGAN_EXECUTED event and writes an audit log entry.
     * Must be called by GameEngineService after each successful shuffle+redraw cycle.
     */
    public void auditMulligan(UUID gameId, UUID playerId, int mulliganNumber,
                               int newHandSize, boolean hasBasicAfterDraw) {
        eventStore.appendEvent(gameId, EventTypeEnum.MULLIGAN_EXECUTED,
                new MulliganAuditPayload(playerId, mulliganNumber, newHandSize, hasBasicAfterDraw));
        log.info("Mulligan #{} — gameId: {}, jugador: {}, mano: {} cartas, Basic en nueva mano: {}",
                mulliganNumber, gameId, playerId, newHandSize, hasBasicAfterDraw);
    }

    private record MulliganAuditPayload(UUID playerId, int mulliganNumber,
                                         int newHandSize, boolean hasBasicPokemon) {}
}
