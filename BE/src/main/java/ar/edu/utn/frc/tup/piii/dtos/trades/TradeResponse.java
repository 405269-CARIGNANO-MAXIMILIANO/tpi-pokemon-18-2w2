package ar.edu.utn.frc.tup.piii.dtos.trades;

import ar.edu.utn.frc.tup.piii.enums.TradeStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record TradeResponse(
        UUID id,
        UUID offererId,
        UUID receiverId,
        TradeCardDto offeredCard,
        TradeCardDto requestedCard,
        TradeStatus status,
        LocalDateTime createdAt,
        LocalDateTime resolvedAt
) {}
