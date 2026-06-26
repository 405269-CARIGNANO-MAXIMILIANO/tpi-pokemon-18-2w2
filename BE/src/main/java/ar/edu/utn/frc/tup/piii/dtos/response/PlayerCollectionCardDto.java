package ar.edu.utn.frc.tup.piii.dtos.response;

import java.time.LocalDateTime;

public record PlayerCollectionCardDto(
        String cardId,
        int quantity,
        LocalDateTime obtainedAt,
        CardResponseDto card
) {}
