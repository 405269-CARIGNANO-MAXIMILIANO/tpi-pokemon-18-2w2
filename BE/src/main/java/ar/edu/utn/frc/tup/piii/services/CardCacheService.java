package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.response.CardResponseDto;

import java.util.List;
import java.util.Optional;

/**
 * Contract for populating and querying the local cards cache.
 */
public interface CardCacheService {

    void loadCardsOnStartup();

    List<CardResponseDto> searchCards(String name, String type, String rarity, String energyType, int page, int size);

    Optional<CardResponseDto> findCardById(String cardId);
}
