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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TradeService {

    private static final int TRADE_UNLOCK_LEVEL = 15;
    private static final int MAX_CARD_QUANTITY = 2;

    private final TradeRepository tradeRepository;
    private final PlayerCollectionRepository collectionRepository;
    private final PlayerRepository playerRepository;
    private final PlayerProgressRepository progressRepository;

    /**
     * Returns all trades (as offerer or receiver) for the authenticated player.
     */
    public TradeListResponse getTradesForPlayer(UUID playerId) {
        List<TradeResponse> trades = tradeRepository.findTradesForPlayer(playerId)
                .stream()
                .map(this::toResponse)
                .toList();
        return new TradeListResponse(trades);
    }

    /**
     * Creates a new PENDING trade offer.
     *
     * @param offererId the authenticated player creating the offer
     * @param req       the trade details
     * @return the created trade
     */
    @Transactional
    public TradeResponse createTrade(UUID offererId, CreateTradeRequest req) {
        if (offererId.equals(req.getReceiverId())) {
            throw new IllegalArgumentException("Cannot create a trade with yourself");
        }

        PlayerProgressEntity progress = progressRepository.findByPlayerId(offererId)
                .orElseThrow(() -> new IllegalArgumentException("Player progress not found"));

        if (progress.getLevel() < TRADE_UNLOCK_LEVEL) {
            throw new IllegalArgumentException("Player level must be at least 15 to create trades");
        }

        if (!playerRepository.existsById(req.getReceiverId())) {
            throw new IllegalArgumentException("Receiver player not found");
        }

        collectionRepository.findByPlayerIdAndCardId(offererId, req.getOfferedCardId())
                .orElseThrow(() -> new IllegalArgumentException("You do not own the offered card"));

        collectionRepository.findByPlayerIdAndCardId(req.getReceiverId(), req.getRequestedCardId())
                .orElseThrow(() -> new IllegalArgumentException("Receiver does not own the requested card"));

        TradeEntity trade = TradeEntity.builder()
                .offererId(offererId)
                .receiverId(req.getReceiverId())
                .offeredCardId(req.getOfferedCardId())
                .requestedCardId(req.getRequestedCardId())
                .status(TradeStatus.PENDING)
                .build();

        tradeRepository.save(trade);
        log.info("Trade created: id={}, offerer={}, receiver={}", trade.getId(), offererId, req.getReceiverId());
        return toResponse(trade);
    }

    /**
     * Accepts a pending trade offer, atomically transferring cards between players.
     *
     * @param tradeId    the trade to accept
     * @param receiverId the authenticated player (must be the trade receiver)
     * @return the updated trade
     */
    @Transactional
    public TradeResponse acceptTrade(UUID tradeId, UUID receiverId) {
        TradeEntity trade = tradeRepository.findById(tradeId)
                .orElseThrow(() -> new IllegalArgumentException("Trade not found"));

        if (!trade.getReceiverId().equals(receiverId)) {
            throw new IllegalArgumentException("You are not the receiver of this trade");
        }
        if (trade.getStatus() != TradeStatus.PENDING) {
            throw new IllegalArgumentException("Trade is not in PENDING status");
        }

        transferCard(trade.getOffererId(), trade.getReceiverId(), trade.getOfferedCardId());
        transferCard(trade.getReceiverId(), trade.getOffererId(), trade.getRequestedCardId());

        trade.setStatus(TradeStatus.ACCEPTED);
        trade.setResolvedAt(LocalDateTime.now());
        tradeRepository.save(trade);

        cancelStalePendingOffers(trade.getOffererId(), trade.getOfferedCardId(), tradeId);

        log.info("Trade accepted: id={}", tradeId);
        return toResponse(trade);
    }

    /**
     * Rejects a pending trade offer.
     *
     * @param tradeId    the trade to reject
     * @param receiverId the authenticated player (must be the trade receiver)
     * @return the updated trade
     */
    @Transactional
    public TradeResponse rejectTrade(UUID tradeId, UUID receiverId) {
        TradeEntity trade = tradeRepository.findById(tradeId)
                .orElseThrow(() -> new IllegalArgumentException("Trade not found"));

        if (!trade.getReceiverId().equals(receiverId)) {
            throw new IllegalArgumentException("You are not the receiver of this trade");
        }
        if (trade.getStatus() != TradeStatus.PENDING) {
            throw new IllegalArgumentException("Trade is not in PENDING status");
        }

        trade.setStatus(TradeStatus.REJECTED);
        trade.setResolvedAt(LocalDateTime.now());
        tradeRepository.save(trade);

        log.info("Trade rejected: id={}", tradeId);
        return toResponse(trade);
    }

    /**
     * Cancels a pending trade offer created by the authenticated player.
     *
     * @param tradeId   the trade to cancel
     * @param offererId the authenticated player (must be the trade offerer)
     */
    @Transactional
    public void cancelTrade(UUID tradeId, UUID offererId) {
        TradeEntity trade = tradeRepository.findById(tradeId)
                .orElseThrow(() -> new IllegalArgumentException("Trade not found"));

        if (!trade.getOffererId().equals(offererId)) {
            throw new IllegalArgumentException("You are not the offerer of this trade");
        }
        if (trade.getStatus() != TradeStatus.PENDING) {
            throw new IllegalArgumentException("Trade is not in PENDING status");
        }

        trade.setStatus(TradeStatus.CANCELLED);
        trade.setResolvedAt(LocalDateTime.now());
        tradeRepository.save(trade);

        log.info("Trade cancelled: id={}", tradeId);
    }

    /**
     * Transfers one copy of a card from fromPlayer to toPlayer.
     * Decrements (or removes) the source row and increments (or inserts) the destination row.
     */
    private void transferCard(UUID fromPlayerId, UUID toPlayerId, String cardId) {
        PlayerCollectionEntity sourceRow = collectionRepository
                .findByPlayerIdAndCardId(fromPlayerId, cardId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Player " + fromPlayerId + " no longer owns card " + cardId));

        if (sourceRow.getQuantity() == 1) {
            collectionRepository.delete(sourceRow);
        } else {
            sourceRow.setQuantity(sourceRow.getQuantity() - 1);
            collectionRepository.save(sourceRow);
        }

        Optional<PlayerCollectionEntity> destRowOpt = collectionRepository
                .findByPlayerIdAndCardId(toPlayerId, cardId);

        if (destRowOpt.isPresent()) {
            PlayerCollectionEntity destRow = destRowOpt.get();
            if (destRow.getQuantity() >= MAX_CARD_QUANTITY) {
                throw new IllegalArgumentException(
                        "Player " + toPlayerId + " already holds maximum quantity of card " + cardId);
            }
            destRow.setQuantity(destRow.getQuantity() + 1);
            collectionRepository.save(destRow);
        } else {
            collectionRepository.save(PlayerCollectionEntity.builder()
                    .playerId(toPlayerId)
                    .cardId(cardId)
                    .quantity(1)
                    .build());
        }
    }

    /**
     * Auto-cancels any remaining PENDING offers from the offerer for the same card.
     * Called after a trade is accepted to prevent orphaned offers for a transferred card.
     */
    private void cancelStalePendingOffers(UUID offererId, String cardId, UUID acceptedTradeId) {
        List<TradeEntity> stale = tradeRepository
                .findPendingOffersByOffererAndCard(offererId, cardId, acceptedTradeId);
        if (!stale.isEmpty()) {
            LocalDateTime now = LocalDateTime.now();
            stale.forEach(t -> {
                t.setStatus(TradeStatus.CANCELLED);
                t.setResolvedAt(now);
            });
            tradeRepository.saveAll(stale);
            log.info("Auto-cancelled {} stale pending trade(s) for offerer={}, card={}", stale.size(), offererId, cardId);
        }
    }

    private TradeResponse toResponse(TradeEntity trade) {
        return new TradeResponse(
                trade.getId(),
                trade.getOffererId(),
                trade.getReceiverId(),
                trade.getOfferedCardId(),
                trade.getRequestedCardId(),
                trade.getStatus(),
                trade.getCreatedAt(),
                trade.getResolvedAt()
        );
    }
}
