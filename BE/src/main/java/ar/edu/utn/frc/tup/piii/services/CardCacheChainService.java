package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.external.CardQuery;
import ar.edu.utn.frc.tup.piii.dtos.external.PokemonTcgCardDto;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Contract for the three-layer cache chain: L1 (Caffeine) → L2 (PostgreSQL) → L3 (API).
 */
public interface CardCacheChainService {

    Optional<PokemonTcgCardDto> getCard(String cardId);

    List<PokemonTcgCardDto> searchCards(CardQuery query);

    List<PokemonTcgCardDto> getCardsBySet(String setCode);

    Optional<PokemonTcgCardDto> fetchFromAPI(String cardId);

    List<PokemonTcgCardDto> searchInAPI(CardQuery query);

    Map<String, PokemonTcgCardDto> bulkFetchAPI(List<String> cardIds);
}
