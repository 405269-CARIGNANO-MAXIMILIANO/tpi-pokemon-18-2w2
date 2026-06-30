package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.engine.EngineCardFactory;
import ar.edu.utn.frc.tup.piii.engine.model.PlayerGameState;
import ar.edu.utn.frc.tup.piii.engine.model.card.EnergyCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonCard;
import ar.edu.utn.frc.tup.piii.engine.model.card.PokemonStage;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.enums.CardTypeEnum;
import ar.edu.utn.frc.tup.piii.enums.EnergyTypeEnum;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.services.AiPlayerService;
import ar.edu.utn.frc.tup.piii.services.CardCacheChainService;
import ar.edu.utn.frc.tup.piii.services.FieldSetupService;
import ar.edu.utn.frc.tup.piii.services.GameBootstrapService;
import ar.edu.utn.frc.tup.piii.services.GameEngineService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GameBootstrapServiceImplTest {

    @Mock private GameEngineService gameEngineService;
    @Mock private FieldSetupService fieldSetupService;
    @Mock private EngineCardFactory cardFactory;
    @Mock private CardCacheChainService cardCacheService;
    @Mock private DeckRepository deckRepository;
    @Mock private AiPlayerService aiPlayerService;

    @InjectMocks private GameBootstrapServiceImpl service;

    private UUID playerId;
    private UUID gameId;
    private DeckEntity playerDeck;
    private DeckEntity aiDeck;

    @BeforeEach
    void setUp() {
        playerId = UUID.randomUUID();
        gameId = UUID.randomUUID();

        playerDeck = new DeckEntity();
        playerDeck.setCards(List.of("card1"));

        aiDeck = new DeckEntity();
        aiDeck.setCards(List.of("card2"));

        lenient().when(gameEngineService.createNewGame(any(), any())).thenReturn(gameId);
        lenient().when(cardCacheService.getCard(anyString())).thenReturn(Optional.empty());
        lenient().when(deckRepository.findByPlayerIdAndIsValid(eq(GameBootstrapService.AI_OPPONENT_ID), eq(true)))
                .thenReturn(List.of(aiDeck));
    }

    @Test
    void startSoloGame_NoAiDeck_ShouldThrowException() {
        when(deckRepository.findByPlayerIdAndIsValid(GameBootstrapService.AI_OPPONENT_ID, true))
                .thenReturn(List.of());

        assertThrows(IllegalStateException.class,
                () -> service.startSoloGame(playerId, playerDeck));
    }

    @Test
    void startSoloGame_Success_ShouldReturnGameId() {
        UUID result = service.startSoloGame(playerId, playerDeck);
        assertEquals(gameId, result);
        verify(gameEngineService).startSetup(eq(gameId), any(), any());
        verify(fieldSetupService).determineStartingPlayer(eq(gameId), eq(playerId), any());
    }

    @Test
    void startPvpGame_Success_ShouldReturnGameId() {
        UUID player2Id = UUID.randomUUID();
        DeckEntity deck2 = new DeckEntity();
        deck2.setCards(List.of());

        UUID result = service.startPvpGame(playerId, playerDeck, player2Id, deck2);

        assertEquals(gameId, result);
        verify(gameEngineService).startSetup(eq(gameId), any(), any());
        verify(fieldSetupService).determineStartingPlayer(eq(gameId), eq(playerId), eq(player2Id));
    }

    @Test
    void startSoloGame_WithNullCardList_ShouldNotThrow() {
        playerDeck.setCards(null);
        assertDoesNotThrow(() -> service.startSoloGame(playerId, playerDeck));
    }

    @Test
    void testPreEnergizeField_EmptyCache() {
        PlayerGameState state = mock(PlayerGameState.class);
        when(cardCacheService.getCard(anyString())).thenReturn(Optional.empty());
        ReflectionTestUtils.invokeMethod(service, "preEnergizeField", state);
        verify(cardFactory, never()).toEngineCard(any());
    }

    @Test
    void testPreEnergizeField_Success() {
        PlayerGameState state = mock(PlayerGameState.class);
        PokemonCard active = mock(PokemonCard.class);
        when(state.getActivePokemon()).thenReturn(active);
        when(state.getBench()).thenReturn(List.of(mock(PokemonCard.class)));

        var cardDto = mock(ar.edu.utn.frc.tup.piii.dtos.external.PokemonTcgCardDto.class);
        when(cardCacheService.getCard(anyString())).thenReturn(Optional.of(cardDto));
        EnergyCard energy = mock(EnergyCard.class);
        when(cardFactory.toEngineCard(any())).thenReturn(energy);

        ReflectionTestUtils.invokeMethod(service, "preEnergizeField", state);
        verify(active, atLeastOnce()).attachEnergy(energy);
    }

    @Test
    void testSeedStartingEnergy_NoRemaining() {
        PlayerGameState state = mock(PlayerGameState.class);
        when(state.moveEnergyToHand(anyInt())).thenReturn(5);
        ReflectionTestUtils.invokeMethod(service, "seedStartingEnergy", state, 5);
        verify(state, never()).addToHand(any());
    }

    @Test
    void testSeedStartingEnergy_RemainingTypes() {
        PlayerGameState state = mock(PlayerGameState.class);
        when(state.moveEnergyToHand(anyInt())).thenReturn(2); // remaining = 3

        PokemonCard p1 = mock(PokemonCard.class);
        when(p1.getCardType()).thenReturn(CardTypeEnum.COLORLESS);

        PokemonCard p2 = mock(PokemonCard.class);
        when(p2.getCardType()).thenReturn(CardTypeEnum.FIRE);

        PokemonCard p3 = mock(PokemonCard.class);
        when(p3.getCardType()).thenReturn(null);

        CardTypeEnum invalidType = mock(CardTypeEnum.class);
        when(invalidType.name()).thenReturn("INVALID");
        PokemonCard p4 = mock(PokemonCard.class);
        when(p4.getCardType()).thenReturn(invalidType);

        when(state.getHand()).thenReturn(List.of(p1, p2, p3, p4));

        ReflectionTestUtils.invokeMethod(service, "seedStartingEnergy", state, 5);
        verify(state, atLeastOnce()).addToHand(any(EnergyCard.class));
    }
}
