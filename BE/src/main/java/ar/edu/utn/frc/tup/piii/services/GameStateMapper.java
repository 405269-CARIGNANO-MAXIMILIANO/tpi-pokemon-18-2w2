package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.response.CardViewDto;
import ar.edu.utn.frc.tup.piii.dtos.response.GameEventDto;
import ar.edu.utn.frc.tup.piii.dtos.response.GameStateResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.OpponentViewDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PlayerViewDto;
import ar.edu.utn.frc.tup.piii.dtos.response.PokemonViewDto;
import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.state.ActiveState;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.SetupState;
import ar.edu.utn.frc.tup.piii.entities.GameEntity;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Builds the per-player {@link GameStateResponseDto} from the authoritative in-memory
 * game state, applying visibility rules:
 * <ul>
 *     <li>the recipient sees their own full hand;</li>
 *     <li>the opponent's hand is reduced to a count;</li>
 *     <li>deck order and prize card identities are never exposed (counts only).</li>
 * </ul>
 */
@Component
public class GameStateMapper {

    /**
     * @param entity   persisted game (authoritative for status, turn number, winner)
     * @param state    live in-memory state (may be {@code null} if the game is not loaded)
     * @param viewerId the player the view is rendered for
     * @param lastEvent optional event to surface with this update
     */
    public GameStateResponseDto toView(GameEntity entity,
                                       GameState state,
                                       UUID viewerId,
                                       GameEventDto lastEvent) {
        Map<UUID, PlayerGameState> states = extractPlayerStates(state);
        UUID opponentId = resolveOpponentId(entity, viewerId);

        PlayerGameState mine = states.get(viewerId);
        PlayerGameState theirs = states.get(opponentId);

        return new GameStateResponseDto(
                entity.getId(),
                entity.getGameState().name(),
                resolvePhase(state),
                entity.getCurrentTurnPlayerId(),
                entity.getTurnNumber() == null ? 0 : entity.getTurnNumber(),
                mine == null ? null : toMyView(mine),
                theirs == null ? null : toOpponentView(theirs),
                entity.getWinnerId(),
                lastEvent
        );
    }

    // ─── Player views ────────────────────────────────────────────────────────

    private PlayerViewDto toMyView(PlayerGameState ps) {
        return new PlayerViewDto(
                ps.getPlayerId(),
                toPokemonView(ps.getActivePokemon()),
                ps.getBench().stream().map(this::toPokemonView).toList(),
                ps.getHand().stream().map(this::toCardView).toList(),
                ps.getHand().size(),
                ps.getDeckSize(),
                ps.getDiscardPile().stream().map(this::toCardView).toList(),
                ps.getPrizeCards().size(),
                ps.getPoints()
        );
    }

    private OpponentViewDto toOpponentView(PlayerGameState ps) {
        // The opponent's hand cards are intentionally omitted — only the count is shared.
        return new OpponentViewDto(
                ps.getPlayerId(),
                toPokemonView(ps.getActivePokemon()),
                ps.getBench().stream().map(this::toPokemonView).toList(),
                ps.getHand().size(),
                ps.getDeckSize(),
                ps.getDiscardPile().stream().map(this::toCardView).toList(),
                ps.getPrizeCards().size(),
                ps.getPoints()
        );
    }

    // ─── Card / Pokémon views ────────────────────────────────────────────────

    private PokemonViewDto toPokemonView(PokemonCard pokemon) {
        if (pokemon == null) {
            return null;
        }
        List<String> energies = pokemon.getAttachedEnergies().stream()
                .map(e -> e.getEnergyType().name())
                .toList();
        List<String> stackable = pokemon.getStackableStatuses().stream()
                .map(Enum::name)
                .toList();
        return new PokemonViewDto(
                pokemon.getId(),
                pokemon.getName(),
                pokemon.getHp(),
                pokemon.getEffectiveHp(),
                pokemon.getDamageCounters(),
                energies,
                pokemon.getPrimaryStatus().name(),
                stackable
        );
    }

    private CardViewDto toCardView(Card card) {
        return new CardViewDto(
                card.getId(),
                card.getName(),
                card.getSuperType().name(),
                card.getCardType() == null ? null : card.getCardType().name()
        );
    }

    // ─── State extraction helpers ────────────────────────────────────────────

    private Map<UUID, PlayerGameState> extractPlayerStates(GameState state) {
        if (state instanceof ActiveState active) {
            return active.getAllPlayerStates();
        }
        if (state instanceof SetupState setup) {
            return setup.getAllPlayerStates();
        }
        return Map.of();
    }

    private String resolvePhase(GameState state) {
        if (state instanceof ActiveState active) {
            return active.getCurrentPhase().name();
        }
        if (state instanceof SetupState setup) {
            return setup.getCurrentPhase().name();
        }
        return null;
    }

    private UUID resolveOpponentId(GameEntity entity, UUID viewerId) {
        if (viewerId == null) {
            return null;
        }
        return viewerId.equals(entity.getPlayer1Id())
                ? entity.getPlayer2Id()
                : entity.getPlayer1Id();
    }
}
