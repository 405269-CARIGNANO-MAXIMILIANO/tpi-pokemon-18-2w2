package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.trades.CreateTradeRequest;
import ar.edu.utn.frc.tup.piii.dtos.trades.TradeListResponse;
import ar.edu.utn.frc.tup.piii.dtos.trades.TradeResponse;

import java.util.UUID;

public interface TradeService {
    TradeListResponse getAllOpenTrades();
    TradeListResponse getOpenTradesForPlayer(UUID playerId);
    TradeListResponse getTradeHistoryForPlayer(UUID playerId);
    TradeResponse createTrade(UUID creatorId, CreateTradeRequest req);
    TradeResponse acceptTrade(UUID tradeId, UUID accepterId);
    void cancelTrade(UUID tradeId, UUID creatorId);
}
