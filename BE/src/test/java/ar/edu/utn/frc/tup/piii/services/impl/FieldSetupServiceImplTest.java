package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.engine.MulliganChecker;
import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.engine.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.state.SetupState;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.GameEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerProgressEntity;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.CoinResultEnum;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.repositories.GameRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerProgressRepository;
import ar.edu.utn.frc.tup.piii.services.CoinTossService;
import ar.edu.utn.frc.tup.piii.services.EventStoreService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FieldSetupServiceImplTest {

    @Mock private DeckRepository deckRepository;
    @Mock private GameRepository gameRepository;
    @Mock private PlayerProgressRepository progressRepository;
    @Mock private MulliganChecker mulliganChecker;
    @Mock private CoinTossService coinTossService;
    @Mock private EventStoreService eventStore;

    @InjectMocks private FieldSetupServiceImpl service;

    private UUID playerId;
    private UUID deckId;
    private UUID gameId;

    @BeforeEach
    void setUp() {
        playerId = UUID.randomUUID();
        deckId = UUID.randomUUID();
        gameId = UUID.randomUUID();
    }

    private PokemonCard makeBasicPokemon(String id, String name) {
        return new PokemonCard(id, name, CardTypeEnum.LIGHTNING, List.of(), false,
                60, List.of(), null, null, PokemonStage.BASIC);
    }

    // ── selectDeckForBattle ───────────────────────────────────────────────────

    @Test
    void selectDeckForBattle_DeckNotFound_ShouldThrow() {
        when(deckRepository.findById(deckId)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,
                () -> service.selectDeckForBattle(playerId, deckId, true));
    }

    @Test
    void selectDeckForBattle_DeckNotBelongsToPlayer_ShouldThrow() {
        DeckEntity deck = new DeckEntity();
        deck.setPlayerId(UUID.randomUUID()); // different player
        deck.setValid(true);
        when(deckRepository.findById(deckId)).thenReturn(Optional.of(deck));
        assertThrows(IllegalArgumentException.class,
                () -> service.selectDeckForBattle(playerId, deckId, true));
    }

    @Test
    void selectDeckForBattle_InvalidDeck_ShouldThrow() {
        DeckEntity deck = new DeckEntity();
        deck.setPlayerId(playerId);
        deck.setValid(false);
        deck.setName("BadDeck");
        when(deckRepository.findById(deckId)).thenReturn(Optional.of(deck));
        assertThrows(IllegalArgumentException.class,
                () -> service.selectDeckForBattle(playerId, deckId, true));
    }

    @Test
    void selectDeckForBattle_SoloMode_ProgressNotFound_ShouldThrow() {
        DeckEntity deck = new DeckEntity();
        deck.setPlayerId(playerId);
        deck.setValid(true);
        deck.setName("GoodDeck");
        when(deckRepository.findById(deckId)).thenReturn(Optional.of(deck));
        when(progressRepository.findByPlayerId(playerId)).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class,
                () -> service.selectDeckForBattle(playerId, deckId, true));
    }

    @Test
    void selectDeckForBattle_VersusMode_NotUnlocked_ShouldThrow() {
        DeckEntity deck = new DeckEntity();
        deck.setPlayerId(playerId);
        deck.setValid(true);
        deck.setName("GoodDeck");
        PlayerProgressEntity progress = new PlayerProgressEntity();
        progress.setVersusModeUnlocked(false);
        when(deckRepository.findById(deckId)).thenReturn(Optional.of(deck));
        when(progressRepository.findByPlayerId(playerId)).thenReturn(Optional.of(progress));

        assertThrows(IllegalArgumentException.class,
                () -> service.selectDeckForBattle(playerId, deckId, false));
    }

    @Test
    void selectDeckForBattle_VersusMode_Unlocked_ShouldReturnDeck() {
        DeckEntity deck = new DeckEntity();
        deck.setPlayerId(playerId);
        deck.setValid(true);
        deck.setName("GoodDeck");
        PlayerProgressEntity progress = new PlayerProgressEntity();
        progress.setVersusModeUnlocked(true);
        when(deckRepository.findById(deckId)).thenReturn(Optional.of(deck));
        when(progressRepository.findByPlayerId(playerId)).thenReturn(Optional.of(progress));

        DeckEntity result = service.selectDeckForBattle(playerId, deckId, false);

        assertSame(deck, result);
    }

    @Test
    void selectDeckForBattle_SoloMode_ProgressFound_ShouldReturnDeck() {
        DeckEntity deck = new DeckEntity();
        deck.setPlayerId(playerId);
        deck.setValid(true);
        deck.setName("GoodDeck");
        PlayerProgressEntity progress = new PlayerProgressEntity();
        when(deckRepository.findById(deckId)).thenReturn(Optional.of(deck));
        when(progressRepository.findByPlayerId(playerId)).thenReturn(Optional.of(progress));

        DeckEntity result = service.selectDeckForBattle(playerId, deckId, true);
        assertSame(deck, result);
    }

    // ── getValidDecks ─────────────────────────────────────────────────────────

    @Test
    void getValidDecks_ShouldDelegateToRepository() {
        List<DeckEntity> decks = List.of(new DeckEntity());
        when(deckRepository.findByPlayerIdAndIsValid(playerId, true)).thenReturn(decks);
        assertEquals(decks, service.getValidDecks(playerId));
    }

    // ── setupStartingHand ─────────────────────────────────────────────────────

    @Test
    void setupStartingHand_ShouldShuffleAndDraw7Cards() {
        PlayerGameState state = new PlayerGameState(playerId,
                new ArrayList<>(List.of(
                    makeBasicPokemon("1","a"), makeBasicPokemon("2","b"),
                    makeBasicPokemon("3","c"), makeBasicPokemon("4","d"),
                    makeBasicPokemon("5","e"), makeBasicPokemon("6","f"),
                    makeBasicPokemon("7","g"), makeBasicPokemon("8","h"))));

        service.setupStartingHand(state);

        assertEquals(7, state.getHand().size());
    }

    // ── applyMulligan ─────────────────────────────────────────────────────────

    @Test
    void applyMulligan_NoMulliganRequired_ShouldReturn0() {
        PlayerGameState state = new PlayerGameState(playerId, new ArrayList<>());
        when(mulliganChecker.isMulliganRequired(any())).thenReturn(false);

        int result = service.applyMulligan(gameId, state);
        assertEquals(0, result);
    }

    @Test
    void applyMulligan_OneMulligan_ShouldReturn1() {
        PlayerGameState state = new PlayerGameState(playerId,
                new ArrayList<>(List.of(makeBasicPokemon("1","a"), makeBasicPokemon("2","b"),
                    makeBasicPokemon("3","c"), makeBasicPokemon("4","d"),
                    makeBasicPokemon("5","e"), makeBasicPokemon("6","f"),
                    makeBasicPokemon("7","g"))));
        // First call: mulligan required; second call: not required
        when(mulliganChecker.isMulliganRequired(any())).thenReturn(true, false);
        when(mulliganChecker.hasExceededLimit(0)).thenReturn(false);
        when(mulliganChecker.hasBasicPokemon(any())).thenReturn(true);

        int result = service.applyMulligan(gameId, state);
        assertEquals(1, result);
    }

    @Test
    void applyMulligan_ExceedsLimit_ShouldStopEarly() {
        PlayerGameState state = new PlayerGameState(playerId, new ArrayList<>());
        when(mulliganChecker.isMulliganRequired(any())).thenReturn(true);
        when(mulliganChecker.hasExceededLimit(0)).thenReturn(true);
        when(mulliganChecker.calculateMulliganCount()).thenReturn(3);

        int result = service.applyMulligan(gameId, state);
        assertEquals(0, result);
    }

    // ── applyMulliganBonus ────────────────────────────────────────────────────

    @Test
    void applyMulliganBonus_ZeroCount_ShouldDrawNothing() {
        PlayerGameState state = new PlayerGameState(playerId, new ArrayList<>());
        int drawn = service.applyMulliganBonus(gameId, state, 0);
        assertEquals(0, drawn);
        verifyNoInteractions(eventStore);
    }

    @Test
    void applyMulliganBonus_ShouldDrawBonusCards() {
        PlayerGameState state = new PlayerGameState(playerId,
                new ArrayList<>(List.of(makeBasicPokemon("1","a"), makeBasicPokemon("2","b"))));

        int drawn = service.applyMulliganBonus(gameId, state, 2);

        assertEquals(2, drawn);
        verify(eventStore).appendEvent(eq(gameId), any(), any());
    }

    // ── setupPrizeCards ───────────────────────────────────────────────────────

    @Test
    void setupPrizeCards_ShouldSetupPrizeDeck() {
        // 6 cards minimum in deck
        List<ar.edu.utn.frc.tup.piii.engine.model.card.Card> cards = new ArrayList<>();
        for (int i = 0; i < 6; i++) cards.add(makeBasicPokemon("p"+i, "Mon"+i));
        PlayerGameState state = new PlayerGameState(playerId, cards);

        service.setupPrizeCards(state);

        assertEquals(6, state.getPrizeCards().size());
        assertEquals(0, state.getDeckSize());
    }

    // ── placeActivePokemon ────────────────────────────────────────────────────

    @Test
    void placeActivePokemon_Success_ShouldSetActive() {
        PokemonCard pikachu = makeBasicPokemon("p1", "Pikachu");
        PlayerGameState state = new PlayerGameState(playerId, new ArrayList<>());
        state.addToHand(pikachu);

        service.placeActivePokemon(state, pikachu);

        assertEquals(pikachu, state.getActivePokemon());
    }

    @Test
    void placeActivePokemon_NotInHand_ShouldThrow() {
        PokemonCard pikachu = makeBasicPokemon("p1", "Pikachu");
        PlayerGameState state = new PlayerGameState(playerId, new ArrayList<>());

        assertThrows(IllegalArgumentException.class,
                () -> service.placeActivePokemon(state, pikachu));
    }

    @Test
    void placeActivePokemon_Stage1_ShouldThrow() {
        PokemonCard raichu = new PokemonCard("p2", "Raichu", CardTypeEnum.LIGHTNING,
                List.of(), false, 90, List.of(), null, null, PokemonStage.STAGE_1);
        PlayerGameState state = new PlayerGameState(playerId, new ArrayList<>());
        state.addToHand(raichu);

        assertThrows(IllegalArgumentException.class,
                () -> service.placeActivePokemon(state, raichu));
    }

    // ── placeBenchPokemon ─────────────────────────────────────────────────────

    @Test
    void placeBenchPokemon_Success_ShouldAddToBench() {
        PokemonCard pikachu = makeBasicPokemon("p1", "Pikachu");
        PlayerGameState state = new PlayerGameState(playerId, new ArrayList<>());
        state.addToHand(pikachu);

        service.placeBenchPokemon(state, pikachu);

        assertEquals(1, state.getBench().size());
    }

    @Test
    void placeBenchPokemon_NotInHand_ShouldThrow() {
        PokemonCard pikachu = makeBasicPokemon("p1", "Pikachu");
        PlayerGameState state = new PlayerGameState(playerId, new ArrayList<>());

        assertThrows(IllegalArgumentException.class,
                () -> service.placeBenchPokemon(state, pikachu));
    }

    // ── determineStartingPlayer ───────────────────────────────────────────────

    @Test
    void determineStartingPlayer_Heads_ShouldChoosePlayer1() {
        UUID player1 = UUID.randomUUID(), player2 = UUID.randomUUID();
        when(coinTossService.tossCoin(gameId)).thenReturn(CoinResultEnum.HEADS);
        when(gameRepository.findById(gameId)).thenReturn(Optional.of(new GameEntity()));

        UUID firstPlayer = service.determineStartingPlayer(gameId, player1, player2);

        assertEquals(player1, firstPlayer);
    }

    @Test
    void determineStartingPlayer_Tails_ShouldChoosePlayer2() {
        UUID player1 = UUID.randomUUID(), player2 = UUID.randomUUID();
        when(coinTossService.tossCoin(gameId)).thenReturn(CoinResultEnum.TAILS);
        when(gameRepository.findById(gameId)).thenReturn(Optional.of(new GameEntity()));

        UUID firstPlayer = service.determineStartingPlayer(gameId, player1, player2);

        assertEquals(player2, firstPlayer);
    }

    @Test
    void determineStartingPlayer_GameNotFound_ShouldStillReturnFirstPlayer() {
        UUID player1 = UUID.randomUUID(), player2 = UUID.randomUUID();
        when(coinTossService.tossCoin(gameId)).thenReturn(CoinResultEnum.HEADS);
        when(gameRepository.findById(gameId)).thenReturn(Optional.empty());

        UUID firstPlayer = service.determineStartingPlayer(gameId, player1, player2);

        assertEquals(player1, firstPlayer);
    }

    // ── isSetupComplete ────────────────────────────────────────────────────────

    @Test
    void isSetupComplete_NonSetupState_ShouldReturnFalse() {
        GameState nonSetupState = mock(GameState.class);
        assertFalse(service.isSetupComplete(nonSetupState));
    }

    @Test
    void isSetupComplete_SetupStateNotConfirmed_ShouldReturnFalse() {
        SetupState setupState = mock(SetupState.class);
        when(setupState.bothPlayersConfirmed()).thenReturn(false);
        assertFalse(service.isSetupComplete(setupState));
    }

    @Test
    void isSetupComplete_SetupStateConfirmed_ShouldReturnTrue() {
        SetupState setupState = mock(SetupState.class);
        when(setupState.bothPlayersConfirmed()).thenReturn(true);
        assertTrue(service.isSetupComplete(setupState));
    }
}
