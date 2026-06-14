package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.response.CardResponseDto;

import java.util.List;

/**
 * Contract for populating and querying the local cards cache.
 */
public interface CardCacheService {

    void loadCardsOnStartup();

    List<CardResponseDto> searchCards(String name, String type, String rarity, int page, int size);
}
