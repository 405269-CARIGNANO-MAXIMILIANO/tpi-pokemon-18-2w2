package ar.edu.utn.frc.tup.piii.engine.state;

import ar.edu.utn.frc.tup.piii.engine.chain.DamageModifier;
import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.engine.model.card.TrainerCard;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TurnPhaseTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.TrainerTypeEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.mockito.quality.Strictness;
import org.mockito.junit.jupiter.MockitoSettings;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ActiveStateTest {

    @Mock private PlayerGameState p1State;
    @Mock private PlayerGameState p2State;

    private UUID gameId;
    private UUID player1Id;
    private UUID player2Id;
    private ActiveState state;

    @BeforeEach
    void setUp() {
        gameId = UUID.randomUUID();
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();

        Map<UUID, PlayerGameState> states = new HashMap<>();
        states.put(player1Id, p1State);
        states.put(player2Id, p2State);
        state = new ActiveState(gameId, states, TurnPhaseTypeEnum.MAIN);
        state.setCurrentTurnPlayerId(player1Id);
    }

    private PokemonCard buildPokemon(String id, String name) {
        return new PokemonCard(id, name, CardTypeEnum.FIRE, List.of(), false,
                60, List.of(), null, null, PokemonStage.BASIC);
    }

    // ── basic getters ─────────────────────────────────────────────────────────

    @Test
    void getGameId_returnsGameId() {
        assertThat(state.getGameId()).isEqualTo(gameId);
    }

    @Test
    void getCurrentPhase_returnsInitialPhase() {
        assertThat(state.getCurrentPhase()).isEqualTo(TurnPhaseTypeEnum.MAIN);
    }

    @Test
    void setCurrentPhase_changesPhase() {
        state.setCurrentPhase(TurnPhaseTypeEnum.ATTACK);
        assertThat(state.getCurrentPhase()).isEqualTo(TurnPhaseTypeEnum.ATTACK);
    }

    @Test
    void getTurnNumber_defaultIsOne() {
        assertThat(state.getTurnNumber()).isEqualTo(1);
    }

    @Test
    void setTurnNumber_changesTurnNumber() {
        state.setTurnNumber(5);
        assertThat(state.getTurnNumber()).isEqualTo(5);
    }

    // ── turn flags ────────────────────────────────────────────────────────────

    @Test
    void resetTurnFlags_clearsAllFlags() {
        state.setEnergyAttachedThisTurn(true);
        state.setRetreatedThisTurn(true);
        state.setSupporterPlayedThisTurn(true);

        state.resetTurnFlags();

        assertFalse(state.isEnergyAttachedThisTurn());
        assertFalse(state.isRetreatedThisTurn());
        assertFalse(state.isSupporterPlayedThisTurn());
    }

    @Test
    void stadiumCard_getAndSet() {
        TrainerCard stadium = new TrainerCard("s1", "Test Stadium", List.of(), false,
                TrainerTypeEnum.STADIUM, "effect", false);
        assertNull(state.getStadiumCard());
        state.setStadiumCard(stadium);
        assertThat(state.getStadiumCard()).isEqualTo(stadium);
    }

    // ── player lookup ─────────────────────────────────────────────────────────

    @Test
    void getCurrentTurnPlayerId_returnsPlayer1() {
        assertThat(state.getCurrentTurnPlayerId()).isEqualTo(player1Id);
    }

    @Test
    void setCurrentTurnPlayerId_changesCurrentPlayer() {
        state.setCurrentTurnPlayerId(player2Id);
        assertThat(state.getCurrentTurnPlayerId()).isEqualTo(player2Id);
    }

    @Test
    void getOpponentPlayerId_returnsOtherPlayer() {
        UUID opponentId = state.getOpponentPlayerId(player1Id);
        assertThat(opponentId).isEqualTo(player2Id);
    }

    @Test
    void getOpponentPlayerId_unknownPlayer_returnsAPlayer() {
        UUID unknownId = UUID.randomUUID();
        UUID opponentId = state.getOpponentPlayerId(unknownId);
        assertThat(opponentId).isIn(player1Id, player2Id);
    }

    // ── getActivePokemon ──────────────────────────────────────────────────────

    @Test
    void getActivePokemon_knownPlayer_returnsOptional() {
        PokemonCard pikachu = buildPokemon("p1", "Pikachu");
        when(p1State.getActivePokemon()).thenReturn(pikachu);

        Optional<PokemonCard> result = state.getActivePokemon(player1Id);
        assertThat(result).contains(pikachu);
    }

    @Test
    void getActivePokemon_unknownPlayer_returnsEmpty() {
        Optional<PokemonCard> result = state.getActivePokemon(UUID.randomUUID());
        assertThat(result).isEmpty();
    }

    @Test
    void getActivePokemon_knownPlayerNoActive_returnsEmpty() {
        when(p1State.getActivePokemon()).thenReturn(null);

        Optional<PokemonCard> result = state.getActivePokemon(player1Id);
        assertThat(result).isEmpty();
    }

    // ── getOpponentActivePokemon ──────────────────────────────────────────────

    @Test
    void getOpponentActivePokemon_attackerOwnedByP1_returnsP2Active() {
        PokemonCard attacker = buildPokemon("a1", "Attacker");
        PokemonCard defender = buildPokemon("d1", "Defender");

        when(p1State.getAllPokemon()).thenReturn(List.of(attacker));
        when(p2State.getAllPokemon()).thenReturn(List.of(defender));
        when(p2State.getActivePokemon()).thenReturn(defender);

        Optional<PokemonCard> result = state.getOpponentActivePokemon(attacker);
        assertThat(result).contains(defender);
    }

    @Test
    void getOpponentActivePokemon_opponentHasNoActive_returnsEmpty() {
        PokemonCard attacker = buildPokemon("a1", "Attacker");

        when(p1State.getAllPokemon()).thenReturn(List.of(attacker));
        when(p2State.getAllPokemon()).thenReturn(List.of());
        when(p2State.getActivePokemon()).thenReturn(null);

        Optional<PokemonCard> result = state.getOpponentActivePokemon(attacker);
        assertThat(result).isEmpty();
    }

    // ── findPokemonById ───────────────────────────────────────────────────────

    @Test
    void findPokemonById_existingPokemon_returnsIt() {
        PokemonCard pokemon = buildPokemon(UUID.randomUUID().toString(), "Pikachu");
        when(p1State.getAllPokemon()).thenReturn(List.of(pokemon));
        when(p2State.getAllPokemon()).thenReturn(List.of());

        Optional<PokemonCard> result = state.findPokemonById(UUID.fromString(pokemon.getId()));
        assertThat(result).contains(pokemon);
    }

    @Test
    void findPokemonById_notFound_returnsEmpty() {
        when(p1State.getAllPokemon()).thenReturn(List.of());
        when(p2State.getAllPokemon()).thenReturn(List.of());

        Optional<PokemonCard> result = state.findPokemonById(UUID.randomUUID());
        assertThat(result).isEmpty();
    }

    // ── getDeckSize ───────────────────────────────────────────────────────────

    @Test
    void getDeckSize_knownPlayer_delegatesToState() {
        when(p1State.getDeckSize()).thenReturn(20);
        assertThat(state.getDeckSize(player1Id)).isEqualTo(20);
    }

    @Test
    void getDeckSize_unknownPlayer_throwsIllegalArgument() {
        assertThatThrownBy(() -> state.getDeckSize(UUID.randomUUID()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Player not found");
    }

    // ── getBench / getPrizeCards / takePrizeCard ──────────────────────────────

    @Test
    void getBench_delegatesToPlayerState() {
        PokemonCard bench = buildPokemon("b1", "Bench");
        when(p1State.getBench()).thenReturn(List.of(bench));
        assertThat(state.getBench(player1Id)).containsExactly(bench);
    }

    @Test
    void getBench_unknownPlayer_throwsIllegalArgument() {
        assertThatThrownBy(() -> state.getBench(UUID.randomUUID()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getPrizeCards_delegatesToPlayerState() {
        when(p1State.getPrizeCards()).thenReturn(List.of());
        assertThat(state.getPrizeCards(player1Id)).isEmpty();
    }

    @Test
    void takePrizeCard_delegatesToPlayerState() {
        Card card = mock(Card.class);
        when(p1State.takePrizeCard()).thenReturn(card);
        assertThat(state.takePrizeCard(player1Id)).isEqualTo(card);
    }

    // ── persistentModifiers ───────────────────────────────────────────────────

    @Test
    void getPersistentModifiers_noneAdded_returnsEmpty() {
        assertThat(state.getPersistentModifiers("pokemon-x")).isEmpty();
    }

    @Test
    void addPersistentModifier_thenGet_returnsModifier() {
        DamageModifier mod = dmg -> dmg.add(BigDecimal.TEN);
        state.addPersistentModifier("pokemon-x", mod);

        List<DamageModifier> mods = state.getPersistentModifiers("pokemon-x");
        assertThat(mods).hasSize(1);
        assertThat(mods.get(0)).isEqualTo(mod);
    }

    @Test
    void addPersistentModifier_multipleForSamePokemon_accumulatesList() {
        DamageModifier mod1 = dmg -> dmg.add(BigDecimal.TEN);
        DamageModifier mod2 = dmg -> dmg.multiply(BigDecimal.valueOf(2));
        state.addPersistentModifier("poke", mod1);
        state.addPersistentModifier("poke", mod2);

        assertThat(state.getPersistentModifiers("poke")).hasSize(2);
    }

    // ── discardCard ───────────────────────────────────────────────────────────

    @Test
    void discardCard_cardInHand_addsToDiscardAndRemovesFromHand() {
        Card card = mock(Card.class);
        when(p1State.getHand()).thenReturn(List.of(card));
        when(p1State.getBench()).thenReturn(List.of());

        state.discardCard(card);

        verify(p1State).addToDiscard(card);
        verify(p1State).removeFromHand(card);
    }

    @Test
    void discardCard_cardOnBench_addsToDiscardAndRemovesFromHand() {
        PokemonCard card = mock(PokemonCard.class);
        when(p1State.getHand()).thenReturn(List.of());
        when(p1State.getBench()).thenReturn(List.of(card));

        state.discardCard(card);

        verify(p1State).addToDiscard(card);
    }

    @Test
    void discardCard_cardNotFound_noInteraction() {
        Card card = mock(Card.class);
        when(p1State.getHand()).thenReturn(List.of());
        when(p1State.getBench()).thenReturn(List.of());
        when(p2State.getHand()).thenReturn(List.of());
        when(p2State.getBench()).thenReturn(List.of());

        // Should not throw
        state.discardCard(card);

        verify(p1State, never()).addToDiscard(any());
        verify(p2State, never()).addToDiscard(any());
    }

    // ── getAllPlayerStates ─────────────────────────────────────────────────────

    @Test
    void getAllPlayerStates_returnsUnmodifiableMapWithBothPlayers() {
        Map<UUID, PlayerGameState> all = state.getAllPlayerStates();
        assertThat(all).containsKeys(player1Id, player2Id);
        assertThatThrownBy(() -> all.put(UUID.randomUUID(), mock(PlayerGameState.class)))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void getPlayerState_returnsCorrectState() {
        assertThat(state.getPlayerState(player1Id)).isEqualTo(p1State);
        assertThat(state.getPlayerState(player2Id)).isEqualTo(p2State);
        assertThat(state.getPlayerState(UUID.randomUUID())).isNull();
    }
}
