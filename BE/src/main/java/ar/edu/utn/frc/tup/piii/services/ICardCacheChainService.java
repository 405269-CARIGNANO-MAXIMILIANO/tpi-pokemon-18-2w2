package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.external.CardQuery;
import ar.edu.utn.frc.tup.piii.dtos.external.PokemonTcgCardDto;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface ICardCacheChainService {
    Optional<PokemonTcgCardDto> getCard(String cardId);
    List<PokemonTcgCardDto> searchCards(CardQuery query);
    List<PokemonTcgCardDto> getCardsBySet(String setCode);
    Optional<PokemonTcgCardDto> fetchFromAPI(String cardId);
    List<PokemonTcgCardDto> searchInAPI(CardQuery query);
    Map<String, PokemonTcgCardDto> bulkFetchAPI(List<String> cardIds);
}
