package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.response.CardResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.trades.CreateTradeRequest;
import ar.edu.utn.frc.tup.piii.dtos.trades.TradeCardDto;
import ar.edu.utn.frc.tup.piii.dtos.trades.TradeListResponse;
import ar.edu.utn.frc.tup.piii.dtos.trades.TradeResponse;
import ar.edu.utn.frc.tup.piii.entities.PlayerCollectionEntity;
import ar.edu.utn.frc.tup.piii.entities.TradeEntity;
import ar.edu.utn.frc.tup.piii.enums.TradeStatus;
import ar.edu.utn.frc.tup.piii.repositories.PlayerCollectionRepository;
import ar.edu.utn.frc.tup.piii.repositories.TradeRepository;
import ar.edu.utn.frc.tup.piii.services.CardCacheService;
import ar.edu.utn.frc.tup.piii.services.TradeService;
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
public class TradeServiceImpl implements TradeService {

    private static final int MAX_OPEN_TRADES = 3;
    private static final int MAX_CARD_QUANTITY = 2;

    private final TradeRepository tradeRepository;
    private final PlayerCollectionRepository collectionRepository;
    private final CardCacheService cardCacheService;

    @Override
    public TradeListResponse getOpenTradesForPlayer(UUID playerId) {
        List<TradeResponse> trades = tradeRepository
                .findByOffererIdAndStatus(playerId, TradeStatus.OPEN)
                .stream()
                .map(this::toResponse)
                .toList();
        return new TradeListResponse(trades);
    }

    @Override
    public TradeListResponse getAllOpenTrades() {
        List<TradeResponse> trades = tradeRepository
                .findByStatus(TradeStatus.OPEN)
                .stream()
                .map(this::toResponse)
                .toList();
        return new TradeListResponse(trades);
    }

    @Override
    public TradeListResponse getTradeHistoryForPlayer(UUID playerId) {
        List<TradeResponse> trades = tradeRepository
                .findHistoryForPlayer(playerId)
                .stream()
                .map(this::toResponse)
                .toList();
        return new TradeListResponse(trades);
    }

    @Override
    @Transactional
    public TradeResponse createTrade(UUID creatorId, CreateTradeRequest req) {
        long openCount = tradeRepository.countByOffererIdAndStatus(creatorId, TradeStatus.OPEN);
        if (openCount >= MAX_OPEN_TRADES) {
            throw new IllegalArgumentException("Maximum of 3 open trades reached");
        }

        collectionRepository.findByPlayerIdAndCardId(creatorId, req.getOfferedCardId())
                .orElseThrow(() -> new IllegalArgumentException("You do not own the offered card"));

        TradeEntity trade = TradeEntity.builder()
                .offererId(creatorId)
                .receiverId(null)
                .offeredCardId(req.getOfferedCardId())
                .requestedCardId(req.getRequestedCardId())
                .status(TradeStatus.OPEN)
                .build();

        tradeRepository.save(trade);
        log.info("Trade created: id={}, creator={}", trade.getId(), creatorId);
        return toResponse(trade);
    }

    @Override
    @Transactional
    public TradeResponse acceptTrade(UUID tradeId, UUID accepterId) {
        TradeEntity trade = tradeRepository.findById(tradeId)
                .orElseThrow(() -> new IllegalArgumentException("Trade not found"));

        if (trade.getStatus() != TradeStatus.OPEN) {
            throw new IllegalArgumentException("Trade is not OPEN");
        }
        if (trade.getOffererId().equals(accepterId)) {
            throw new IllegalArgumentException("You cannot accept your own trade");
        }

        collectionRepository.findByPlayerIdAndCardId(accepterId, trade.getRequestedCardId())
                .orElseThrow(() -> new IllegalArgumentException("You do not own the requested card"));

        Optional<PlayerCollectionEntity> creatorCard = collectionRepository
                .findByPlayerIdAndCardId(trade.getOffererId(), trade.getOfferedCardId());

        if (creatorCard.isEmpty()) {
            trade.setStatus(TradeStatus.INCOMPLETE);
            trade.setResolvedAt(LocalDateTime.now());
            tradeRepository.save(trade);
            log.info("Trade marked INCOMPLETE (creator lost card): id={}", tradeId);
            return toResponse(trade);
        }

        transferCard(trade.getOffererId(), accepterId, trade.getOfferedCardId());
        transferCard(accepterId, trade.getOffererId(), trade.getRequestedCardId());

        trade.setReceiverId(accepterId);
        trade.setStatus(TradeStatus.COMPLETED);
        trade.setResolvedAt(LocalDateTime.now());
        tradeRepository.save(trade);

        log.info("Trade completed: id={}, accepter={}", tradeId, accepterId);
        return toResponse(trade);
    }

    @Override
    @Transactional
    public void cancelTrade(UUID tradeId, UUID creatorId) {
        TradeEntity trade = tradeRepository.findById(tradeId)
                .orElseThrow(() -> new IllegalArgumentException("Trade not found"));

        if (!trade.getOffererId().equals(creatorId)) {
            throw new IllegalArgumentException("You are not the creator of this trade");
        }
        if (trade.getStatus() != TradeStatus.OPEN) {
            throw new IllegalArgumentException("Trade is not OPEN");
        }

        trade.setStatus(TradeStatus.CANCELLED);
        trade.setResolvedAt(LocalDateTime.now());
        tradeRepository.save(trade);

        log.info("Trade cancelled: id={}", tradeId);
    }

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

    private TradeResponse toResponse(TradeEntity trade) {
        return new TradeResponse(
                trade.getId(),
                trade.getOffererId(),
                trade.getReceiverId(),
                toTradeCardDto(trade.getOfferedCardId()),
                toTradeCardDto(trade.getRequestedCardId()),
                trade.getStatus(),
                trade.getCreatedAt(),
                trade.getResolvedAt()
        );
    }

    private TradeCardDto toTradeCardDto(String cardId) {
        return cardCacheService.findCardById(cardId)
                .map(card -> new TradeCardDto(
                        card.id(),
                        card.name(),
                        card.images() != null ? card.images().small() : null
                ))
                .orElse(new TradeCardDto(cardId, null, null));
    }
}
