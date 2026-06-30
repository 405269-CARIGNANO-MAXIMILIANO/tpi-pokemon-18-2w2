package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.external.PokemonTcgCardDto;
import ar.edu.utn.frc.tup.piii.dtos.response.CardResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.trades.CreateTradeRequest;
import ar.edu.utn.frc.tup.piii.dtos.trades.TradeListResponse;
import ar.edu.utn.frc.tup.piii.dtos.trades.TradeResponse;
import ar.edu.utn.frc.tup.piii.entities.PlayerCollectionEntity;
import ar.edu.utn.frc.tup.piii.entities.TradeEntity;
import ar.edu.utn.frc.tup.piii.enums.TradeStatus;
import ar.edu.utn.frc.tup.piii.repositories.PlayerCollectionRepository;
import ar.edu.utn.frc.tup.piii.repositories.TradeRepository;
import ar.edu.utn.frc.tup.piii.services.CardCacheService;
import ar.edu.utn.frc.tup.piii.services.impl.TradeServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TradeServiceImplTest {

    @Mock
    private TradeRepository tradeRepository;
    @Mock
    private PlayerCollectionRepository collectionRepository;
    @Mock

    private CardCacheService cardCacheService;

    private TradeServiceImpl service;

    private final UUID CREATOR_ID = UUID.randomUUID();
    private final UUID ACCEPTER_ID = UUID.randomUUID();
    private final UUID TRADE_ID = UUID.randomUUID();
    private static final String OFFERED_CARD = "xy1-1";
    private static final String REQUESTED_CARD = "xy1-2";

    @BeforeEach
    void setUp() {
        service = new TradeServiceImpl(tradeRepository, collectionRepository, cardCacheService);
    }

    private TradeEntity openTrade() {
        return TradeEntity.builder()
                .id(TRADE_ID)
                .offererId(CREATOR_ID)
                .receiverId(null)
                .offeredCardId(OFFERED_CARD)
                .requestedCardId(REQUESTED_CARD)
                .status(TradeStatus.OPEN)
                .createdAt(LocalDateTime.now())
                .build();
    }

    private PlayerCollectionEntity collection(UUID playerId, String cardId, int qty) {
        return PlayerCollectionEntity.builder()
                .id(UUID.randomUUID())
                .playerId(playerId)
                .cardId(cardId)
                .quantity(qty)
                .build();
    }

    // --- getOpenTradesForPlayer ---

    @Test
    void getOpenTradesForPlayer_returnsMappedList() {
        when(tradeRepository.findByOffererIdAndStatus(CREATOR_ID, TradeStatus.OPEN))
                .thenReturn(List.of(openTrade()));

        TradeListResponse result = service.getOpenTradesForPlayer(CREATOR_ID);

        assertThat(result.trades()).hasSize(1);
        assertThat(result.trades().get(0).status()).isEqualTo(TradeStatus.OPEN);
    }

    @Test
    void getOpenTradesForPlayer_returnsEmptyList() {
        when(tradeRepository.findByOffererIdAndStatus(CREATOR_ID, TradeStatus.OPEN))
                .thenReturn(Collections.emptyList());

        TradeListResponse result = service.getOpenTradesForPlayer(CREATOR_ID);

        assertThat(result.trades()).isEmpty();
    }

    // --- getAllOpenTrades ---

    @Test
    void getAllOpenTrades_returnsMappedList() {
        when(tradeRepository.findByStatus(TradeStatus.OPEN)).thenReturn(List.of(openTrade()));

        TradeListResponse result = service.getAllOpenTrades();

        assertThat(result.trades()).hasSize(1);
    }

    @Test
    void getAllOpenTrades_returnsEmptyList() {
        when(tradeRepository.findByStatus(TradeStatus.OPEN)).thenReturn(Collections.emptyList());

        assertThat(service.getAllOpenTrades().trades()).isEmpty();
    }

    // --- getTradeHistoryForPlayer ---

    @Test
    void getTradeHistoryForPlayer_returnsMappedList() {
        TradeEntity completed = openTrade();
        completed.setStatus(TradeStatus.COMPLETED);
        when(tradeRepository.findHistoryForPlayer(CREATOR_ID)).thenReturn(List.of(completed));

        TradeListResponse result = service.getTradeHistoryForPlayer(CREATOR_ID);

        assertThat(result.trades()).hasSize(1);
        assertThat(result.trades().get(0).status()).isEqualTo(TradeStatus.COMPLETED);
    }

    // --- createTrade ---

    @Test
    void createTrade_success() {
        when(tradeRepository.countByOffererIdAndStatus(CREATOR_ID, TradeStatus.OPEN)).thenReturn(0L);
        when(collectionRepository.findByPlayerIdAndCardId(CREATOR_ID, OFFERED_CARD))
                .thenReturn(Optional.of(collection(CREATOR_ID, OFFERED_CARD, 1)));
        when(tradeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        CreateTradeRequest req = new CreateTradeRequest(OFFERED_CARD, REQUESTED_CARD);
        TradeResponse result = service.createTrade(CREATOR_ID, req);

        assertThat(result.offererId()).isEqualTo(CREATOR_ID);
        assertThat(result.receiverId()).isNull();
        assertThat(result.status()).isEqualTo(TradeStatus.OPEN);
        verify(tradeRepository).save(any(TradeEntity.class));
    }

    @Test
    void createTrade_throwsWhenMaxOpenTradesReached() {
        when(tradeRepository.countByOffererIdAndStatus(CREATOR_ID, TradeStatus.OPEN)).thenReturn(3L);

        assertThatThrownBy(() -> service.createTrade(CREATOR_ID, new CreateTradeRequest(OFFERED_CARD, REQUESTED_CARD)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Maximum of 3 open trades reached");
    }

    @Test
    void createTrade_throwsWhenCreatorDoesNotOwnOfferedCard() {
        when(tradeRepository.countByOffererIdAndStatus(CREATOR_ID, TradeStatus.OPEN)).thenReturn(0L);
        when(collectionRepository.findByPlayerIdAndCardId(CREATOR_ID, OFFERED_CARD))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createTrade(CREATOR_ID, new CreateTradeRequest(OFFERED_CARD, REQUESTED_CARD)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("You do not own the offered card");
    }

    // --- acceptTrade ---

    @Test
    void acceptTrade_success_completedAndCardsSwapped() {
        TradeEntity trade = openTrade();
        when(tradeRepository.findById(TRADE_ID)).thenReturn(Optional.of(trade));
        when(collectionRepository.findByPlayerIdAndCardId(ACCEPTER_ID, REQUESTED_CARD))
                .thenReturn(Optional.of(collection(ACCEPTER_ID, REQUESTED_CARD, 1)));
        when(collectionRepository.findByPlayerIdAndCardId(CREATOR_ID, OFFERED_CARD))
                .thenReturn(Optional.of(collection(CREATOR_ID, OFFERED_CARD, 1)));
        when(collectionRepository.findByPlayerIdAndCardId(ACCEPTER_ID, OFFERED_CARD))
                .thenReturn(Optional.empty());
        when(collectionRepository.findByPlayerIdAndCardId(CREATOR_ID, REQUESTED_CARD))
                .thenReturn(Optional.empty());
        when(tradeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        TradeResponse result = service.acceptTrade(TRADE_ID, ACCEPTER_ID);

        assertThat(result.status()).isEqualTo(TradeStatus.COMPLETED);
        assertThat(result.receiverId()).isEqualTo(ACCEPTER_ID);
        assertThat(result.resolvedAt()).isNotNull();
    }

    @Test
    void acceptTrade_incompleteWhenCreatorLostOfferedCard() {
        TradeEntity trade = openTrade();
        when(tradeRepository.findById(TRADE_ID)).thenReturn(Optional.of(trade));
        when(collectionRepository.findByPlayerIdAndCardId(ACCEPTER_ID, REQUESTED_CARD))
                .thenReturn(Optional.of(collection(ACCEPTER_ID, REQUESTED_CARD, 1)));
        when(collectionRepository.findByPlayerIdAndCardId(CREATOR_ID, OFFERED_CARD))
                .thenReturn(Optional.empty());
        when(tradeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        TradeResponse result = service.acceptTrade(TRADE_ID, ACCEPTER_ID);

        assertThat(result.status()).isEqualTo(TradeStatus.INCOMPLETE);
        verify(collectionRepository, never()).delete(any());
    }

    @Test
    void acceptTrade_throwsWhenTradeNotFound() {
        when(tradeRepository.findById(TRADE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.acceptTrade(TRADE_ID, ACCEPTER_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Trade not found");
    }

    @Test
    void acceptTrade_throwsWhenTradeNotOpen() {
        TradeEntity trade = openTrade();
        trade.setStatus(TradeStatus.CANCELLED);
        when(tradeRepository.findById(TRADE_ID)).thenReturn(Optional.of(trade));

        assertThatThrownBy(() -> service.acceptTrade(TRADE_ID, ACCEPTER_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Trade is not OPEN");
    }

    @Test
    void acceptTrade_throwsWhenAccepterIsCreator() {
        when(tradeRepository.findById(TRADE_ID)).thenReturn(Optional.of(openTrade()));

        assertThatThrownBy(() -> service.acceptTrade(TRADE_ID, CREATOR_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("cannot accept your own trade");
    }

    @Test
    void acceptTrade_throwsWhenAccepterDoesNotOwnRequestedCard() {
        when(tradeRepository.findById(TRADE_ID)).thenReturn(Optional.of(openTrade()));
        when(collectionRepository.findByPlayerIdAndCardId(ACCEPTER_ID, REQUESTED_CARD))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.acceptTrade(TRADE_ID, ACCEPTER_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("You do not own the requested card");
    }

    @Test
    void acceptTrade_throwsWhenAccepterAlreadyHoldsMaxQuantityOfOfferedCard() {
        when(tradeRepository.findById(TRADE_ID)).thenReturn(Optional.of(openTrade()));
        when(collectionRepository.findByPlayerIdAndCardId(ACCEPTER_ID, REQUESTED_CARD))
                .thenReturn(Optional.of(collection(ACCEPTER_ID, REQUESTED_CARD, 1)));
        when(collectionRepository.findByPlayerIdAndCardId(CREATOR_ID, OFFERED_CARD))
                .thenReturn(Optional.of(collection(CREATOR_ID, OFFERED_CARD, 1)));
        when(collectionRepository.findByPlayerIdAndCardId(ACCEPTER_ID, OFFERED_CARD))
                .thenReturn(Optional.of(collection(ACCEPTER_ID, OFFERED_CARD, 2)));

        assertThatThrownBy(() -> service.acceptTrade(TRADE_ID, ACCEPTER_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("maximum quantity");
    }

    // --- cancelTrade ---

    @Test
    void cancelTrade_success() {
        when(tradeRepository.findById(TRADE_ID)).thenReturn(Optional.of(openTrade()));
        when(tradeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.cancelTrade(TRADE_ID, CREATOR_ID);

        ArgumentCaptor<TradeEntity> captor = ArgumentCaptor.forClass(TradeEntity.class);
        verify(tradeRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(TradeStatus.CANCELLED);
        assertThat(captor.getValue().getResolvedAt()).isNotNull();
    }

    @Test
    void cancelTrade_throwsWhenCallerIsNotCreator() {
        when(tradeRepository.findById(TRADE_ID)).thenReturn(Optional.of(openTrade()));

        assertThatThrownBy(() -> service.cancelTrade(TRADE_ID, ACCEPTER_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("You are not the creator");
    }

    @Test
    void cancelTrade_throwsWhenStatusNotOpen() {
        TradeEntity trade = openTrade();
        trade.setStatus(TradeStatus.COMPLETED);
        when(tradeRepository.findById(TRADE_ID)).thenReturn(Optional.of(trade));

        assertThatThrownBy(() -> service.cancelTrade(TRADE_ID, CREATOR_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Trade is not OPEN");
    }
}
