package ar.edu.utn.frc.tup.piii.dtos.response;

import java.util.List;
import java.util.UUID;

public record DeckResponseDto(
        UUID id,
        String name,
        int cardCount,
        int energyTypeCount,
        boolean isValid,
        List<String> cardIds
) {}
