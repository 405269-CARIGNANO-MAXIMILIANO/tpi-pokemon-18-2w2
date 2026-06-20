package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.trades.CreateTradeRequest;
import ar.edu.utn.frc.tup.piii.dtos.trades.TradeListResponse;
import ar.edu.utn.frc.tup.piii.dtos.trades.TradeResponse;
import ar.edu.utn.frc.tup.piii.entities.PlayerCollectionEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerProgressEntity;
import ar.edu.utn.frc.tup.piii.entities.TradeEntity;
import ar.edu.utn.frc.tup.piii.enums.TradeStatus;
import ar.edu.utn.frc.tup.piii.repositories.PlayerCollectionRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerProgressRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.repositories.TradeRepository;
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
class TradeServiceTest {

    @Mock
    private TradeRepository tradeRepository;
    @Mock
    private PlayerCollectionRepository collectionRepository;
    @Mock
    private PlayerRepository playerRepository;
    @Mock
    private PlayerProgressRepository progressRepository;

    private TradeService service;

    private final UUID OFFERER_ID = UUID.randomUUID();
    private final UUID RECEIVER_ID = UUID.randomUUID();
    private final UUID TRADE_ID = UUID.randomUUID();
    private static final String OFFERED_CARD = "xy1-1";
    private static final String REQUESTED_CARD = "xy1-2";

    @BeforeEach
    void setUp() {
        service = new TradeService(tradeRepository, collectionRepository, playerRepository, progressRepository);
    }

    // --- helpers ---

    private TradeEntity pendingTrade() {
        return TradeEntity.builder()
                .id(TRADE_ID)
                .offererId(OFFERER_ID)
                .receiverId(RECEIVER_ID)
                .offeredCardId(OFFERED_CARD)
                .requestedCardId(REQUESTED_CARD)
                .status(TradeStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();
    }

    private PlayerProgressEntity progressWithLevel(UUID playerId, int level) {
        return PlayerProgressEntity.builder()
                .playerId(playerId)
                .level(level)
                .tradeUnlocked(level >= 15)
                .build();
    }

    private PlayerCollectionEntity collectionRow(UUID playerId, String cardId, int qty) {
        return PlayerCollectionEntity.builder()
                .id(UUID.randomUUID())
                .playerId(playerId)
                .cardId(cardId)
                .quantity(qty)
                .build();
    }

    private CreateTradeRequest validRequest() {
        return CreateTradeRequest.builder()
                .receiverId(RECEIVER_ID)
                .offeredCardId(OFFERED_CARD)
                .requestedCardId(REQUESTED_CARD)
                .build();
    }

    // --- getTradesForPlayer ---

    @Test
    void getTradesForPlayer_returnsMappedList() {
        TradeEntity t = pendingTrade();
        when(tradeRepository.findTradesForPlayer(OFFERER_ID)).thenReturn(List.of(t));

        TradeListResponse result = service.getTradesForPlayer(OFFERER_ID);

        assertThat(result.trades()).hasSize(1);
        assertThat(result.trades().get(0).id()).isEqualTo(TRADE_ID);
        assertThat(result.trades().get(0).status()).isEqualTo(TradeStatus.PENDING);
    }

    @Test
    void getTradesForPlayer_returnsEmptyList() {
        when(tradeRepository.findTradesForPlayer(OFFERER_ID)).thenReturn(Collections.emptyList());

        TradeListResponse result = service.getTradesForPlayer(OFFERER_ID);

        assertThat(result.trades()).isEmpty();
    }

    // --- createTrade ---

    @Test
    void createTrade_success() {
        when(progressRepository.findByPlayerId(OFFERER_ID))
                .thenReturn(Optional.of(progressWithLevel(OFFERER_ID, 15)));
        when(playerRepository.existsById(RECEIVER_ID)).thenReturn(true);
        when(collectionRepository.findByPlayerIdAndCardId(OFFERER_ID, OFFERED_CARD))
                .thenReturn(Optional.of(collectionRow(OFFERER_ID, OFFERED_CARD, 1)));
        when(collectionRepository.findByPlayerIdAndCardId(RECEIVER_ID, REQUESTED_CARD))
                .thenReturn(Optional.of(collectionRow(RECEIVER_ID, REQUESTED_CARD, 1)));
        when(tradeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        TradeResponse result = service.createTrade(OFFERER_ID, validRequest());

        assertThat(result.offererId()).isEqualTo(OFFERER_ID);
        assertThat(result.receiverId()).isEqualTo(RECEIVER_ID);
        assertThat(result.status()).isEqualTo(TradeStatus.PENDING);
        verify(tradeRepository).save(any(TradeEntity.class));
    }

    @Test
    void createTrade_throwsWhenSelfTrade() {
        CreateTradeRequest req = CreateTradeRequest.builder()
                .receiverId(OFFERER_ID)
                .offeredCardId(OFFERED_CARD)
                .requestedCardId(REQUESTED_CARD)
                .build();

        assertThatThrownBy(() -> service.createTrade(OFFERER_ID, req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Cannot create a trade with yourself");
    }

    @Test
    void createTrade_throwsWhenLevelTooLow() {
        when(progressRepository.findByPlayerId(OFFERER_ID))
                .thenReturn(Optional.of(progressWithLevel(OFFERER_ID, 14)));

        assertThatThrownBy(() -> service.createTrade(OFFERER_ID, validRequest()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("level must be at least 15");
    }

    @Test
    void createTrade_throwsWhenReceiverNotFound() {
        when(progressRepository.findByPlayerId(OFFERER_ID))
                .thenReturn(Optional.of(progressWithLevel(OFFERER_ID, 20)));
        when(playerRepository.existsById(RECEIVER_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.createTrade(OFFERER_ID, validRequest()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Receiver player not found");
    }

    @Test
    void createTrade_throwsWhenOffererDoesNotOwnCard() {
        when(progressRepository.findByPlayerId(OFFERER_ID))
                .thenReturn(Optional.of(progressWithLevel(OFFERER_ID, 15)));
        when(playerRepository.existsById(RECEIVER_ID)).thenReturn(true);
        when(collectionRepository.findByPlayerIdAndCardId(OFFERER_ID, OFFERED_CARD))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createTrade(OFFERER_ID, validRequest()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("You do not own the offered card");
    }

    @Test
    void createTrade_throwsWhenReceiverDoesNotOwnRequestedCard() {
        when(progressRepository.findByPlayerId(OFFERER_ID))
                .thenReturn(Optional.of(progressWithLevel(OFFERER_ID, 15)));
        when(playerRepository.existsById(RECEIVER_ID)).thenReturn(true);
        when(collectionRepository.findByPlayerIdAndCardId(OFFERER_ID, OFFERED_CARD))
                .thenReturn(Optional.of(collectionRow(OFFERER_ID, OFFERED_CARD, 1)));
        when(collectionRepository.findByPlayerIdAndCardId(RECEIVER_ID, REQUESTED_CARD))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createTrade(OFFERER_ID, validRequest()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Receiver does not own the requested card");
    }

    // --- acceptTrade ---

    @Test
    void acceptTrade_success_decrementsQuantityWhenAboveOne() {
        TradeEntity trade = pendingTrade();
        PlayerCollectionEntity offererOffered = collectionRow(OFFERER_ID, OFFERED_CARD, 2);
        PlayerCollectionEntity receiverRequested = collectionRow(RECEIVER_ID, REQUESTED_CARD, 1);
        PlayerCollectionEntity receiverOfferedExisting = collectionRow(RECEIVER_ID, OFFERED_CARD, 1);
        PlayerCollectionEntity offererRequestedExisting = collectionRow(OFFERER_ID, REQUESTED_CARD, 1);

        when(tradeRepository.findById(TRADE_ID)).thenReturn(Optional.of(trade));
        when(collectionRepository.findByPlayerIdAndCardId(OFFERER_ID, OFFERED_CARD))
                .thenReturn(Optional.of(offererOffered));
        when(collectionRepository.findByPlayerIdAndCardId(RECEIVER_ID, OFFERED_CARD))
                .thenReturn(Optional.of(receiverOfferedExisting));
        when(collectionRepository.findByPlayerIdAndCardId(RECEIVER_ID, REQUESTED_CARD))
                .thenReturn(Optional.of(receiverRequested));
        when(collectionRepository.findByPlayerIdAndCardId(OFFERER_ID, REQUESTED_CARD))
                .thenReturn(Optional.of(offererRequestedExisting));
        when(tradeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(tradeRepository.findPendingOffersByOffererAndCard(any(), any(), any()))
                .thenReturn(Collections.emptyList());

        TradeResponse result = service.acceptTrade(TRADE_ID, RECEIVER_ID);

        assertThat(result.status()).isEqualTo(TradeStatus.ACCEPTED);
        assertThat(result.resolvedAt()).isNotNull();
        verify(collectionRepository, never()).delete(any());
    }

    @Test
    void acceptTrade_success_deletesRowWhenQuantityIsOne() {
        TradeEntity trade = pendingTrade();
        PlayerCollectionEntity offererOffered = collectionRow(OFFERER_ID, OFFERED_CARD, 1);
        PlayerCollectionEntity receiverRequested = collectionRow(RECEIVER_ID, REQUESTED_CARD, 1);

        when(tradeRepository.findById(TRADE_ID)).thenReturn(Optional.of(trade));
        when(collectionRepository.findByPlayerIdAndCardId(OFFERER_ID, OFFERED_CARD))
                .thenReturn(Optional.of(offererOffered));
        when(collectionRepository.findByPlayerIdAndCardId(RECEIVER_ID, OFFERED_CARD))
                .thenReturn(Optional.empty());
        when(collectionRepository.findByPlayerIdAndCardId(RECEIVER_ID, REQUESTED_CARD))
                .thenReturn(Optional.of(receiverRequested));
        when(collectionRepository.findByPlayerIdAndCardId(OFFERER_ID, REQUESTED_CARD))
                .thenReturn(Optional.empty());
        when(tradeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(tradeRepository.findPendingOffersByOffererAndCard(any(), any(), any()))
                .thenReturn(Collections.emptyList());

        service.acceptTrade(TRADE_ID, RECEIVER_ID);

        ArgumentCaptor<PlayerCollectionEntity> deleteCaptor = ArgumentCaptor.forClass(PlayerCollectionEntity.class);
        verify(collectionRepository).delete(deleteCaptor.capture());
        assertThat(deleteCaptor.getValue().getCardId()).isEqualTo(OFFERED_CARD);
    }

    @Test
    void acceptTrade_success_createsNewRowWhenReceiverLacksOfferedCard() {
        TradeEntity trade = pendingTrade();
        when(tradeRepository.findById(TRADE_ID)).thenReturn(Optional.of(trade));
        when(collectionRepository.findByPlayerIdAndCardId(OFFERER_ID, OFFERED_CARD))
                .thenReturn(Optional.of(collectionRow(OFFERER_ID, OFFERED_CARD, 1)));
        when(collectionRepository.findByPlayerIdAndCardId(RECEIVER_ID, OFFERED_CARD))
                .thenReturn(Optional.empty());
        when(collectionRepository.findByPlayerIdAndCardId(RECEIVER_ID, REQUESTED_CARD))
                .thenReturn(Optional.of(collectionRow(RECEIVER_ID, REQUESTED_CARD, 1)));
        when(collectionRepository.findByPlayerIdAndCardId(OFFERER_ID, REQUESTED_CARD))
                .thenReturn(Optional.empty());
        when(tradeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(tradeRepository.findPendingOffersByOffererAndCard(any(), any(), any()))
                .thenReturn(Collections.emptyList());

        service.acceptTrade(TRADE_ID, RECEIVER_ID);

        ArgumentCaptor<PlayerCollectionEntity> saveCaptor = ArgumentCaptor.forClass(PlayerCollectionEntity.class);
        verify(collectionRepository).save(saveCaptor.capture());
        assertThat(saveCaptor.getValue().getPlayerId()).isEqualTo(RECEIVER_ID);
        assertThat(saveCaptor.getValue().getCardId()).isEqualTo(OFFERED_CARD);
        assertThat(saveCaptor.getValue().getQuantity()).isEqualTo(1);
    }

    @Test
    void acceptTrade_throwsWhenTradeNotFound() {
        when(tradeRepository.findById(TRADE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.acceptTrade(TRADE_ID, RECEIVER_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Trade not found");
    }

    @Test
    void acceptTrade_throwsWhenCallerIsNotReceiver() {
        when(tradeRepository.findById(TRADE_ID)).thenReturn(Optional.of(pendingTrade()));

        assertThatThrownBy(() -> service.acceptTrade(TRADE_ID, OFFERER_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("You are not the receiver");
    }

    @Test
    void acceptTrade_throwsWhenStatusNotPending() {
        TradeEntity trade = pendingTrade();
        trade.setStatus(TradeStatus.CANCELLED);
        when(tradeRepository.findById(TRADE_ID)).thenReturn(Optional.of(trade));

        assertThatThrownBy(() -> service.acceptTrade(TRADE_ID, RECEIVER_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not in PENDING status");
    }

    @Test
    void acceptTrade_throwsWhenOffererNoLongerOwnsCard() {
        when(tradeRepository.findById(TRADE_ID)).thenReturn(Optional.of(pendingTrade()));
        when(collectionRepository.findByPlayerIdAndCardId(OFFERER_ID, OFFERED_CARD))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.acceptTrade(TRADE_ID, RECEIVER_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("no longer owns card");
    }

    @Test
    void acceptTrade_throwsWhenReceiverAlreadyHoldsMaxQuantity() {
        when(tradeRepository.findById(TRADE_ID)).thenReturn(Optional.of(pendingTrade()));
        when(collectionRepository.findByPlayerIdAndCardId(OFFERER_ID, OFFERED_CARD))
                .thenReturn(Optional.of(collectionRow(OFFERER_ID, OFFERED_CARD, 1)));
        when(collectionRepository.findByPlayerIdAndCardId(RECEIVER_ID, OFFERED_CARD))
                .thenReturn(Optional.of(collectionRow(RECEIVER_ID, OFFERED_CARD, 2)));

        assertThatThrownBy(() -> service.acceptTrade(TRADE_ID, RECEIVER_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("maximum quantity");
    }

    // --- rejectTrade ---

    @Test
    void rejectTrade_success() {
        when(tradeRepository.findById(TRADE_ID)).thenReturn(Optional.of(pendingTrade()));
        when(tradeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        TradeResponse result = service.rejectTrade(TRADE_ID, RECEIVER_ID);

        assertThat(result.status()).isEqualTo(TradeStatus.REJECTED);
        assertThat(result.resolvedAt()).isNotNull();
    }

    @Test
    void rejectTrade_throwsWhenCallerIsNotReceiver() {
        when(tradeRepository.findById(TRADE_ID)).thenReturn(Optional.of(pendingTrade()));

        assertThatThrownBy(() -> service.rejectTrade(TRADE_ID, OFFERER_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("You are not the receiver");
    }

    @Test
    void rejectTrade_throwsWhenStatusNotPending() {
        TradeEntity trade = pendingTrade();
        trade.setStatus(TradeStatus.ACCEPTED);
        when(tradeRepository.findById(TRADE_ID)).thenReturn(Optional.of(trade));

        assertThatThrownBy(() -> service.rejectTrade(TRADE_ID, RECEIVER_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not in PENDING status");
    }

    // --- cancelTrade ---

    @Test
    void cancelTrade_success() {
        when(tradeRepository.findById(TRADE_ID)).thenReturn(Optional.of(pendingTrade()));
        when(tradeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.cancelTrade(TRADE_ID, OFFERER_ID);

        ArgumentCaptor<TradeEntity> captor = ArgumentCaptor.forClass(TradeEntity.class);
        verify(tradeRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(TradeStatus.CANCELLED);
        assertThat(captor.getValue().getResolvedAt()).isNotNull();
    }

    @Test
    void cancelTrade_throwsWhenCallerIsNotOfferer() {
        when(tradeRepository.findById(TRADE_ID)).thenReturn(Optional.of(pendingTrade()));

        assertThatThrownBy(() -> service.cancelTrade(TRADE_ID, RECEIVER_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("You are not the offerer");
    }

    @Test
    void cancelTrade_throwsWhenStatusNotPending() {
        TradeEntity trade = pendingTrade();
        trade.setStatus(TradeStatus.REJECTED);
        when(tradeRepository.findById(TRADE_ID)).thenReturn(Optional.of(trade));

        assertThatThrownBy(() -> service.cancelTrade(TRADE_ID, OFFERER_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not in PENDING status");
    }
}
