package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.cache.L1CardCache;
import ar.edu.utn.frc.tup.piii.cache.L2CardCache;
import ar.edu.utn.frc.tup.piii.cache.PokemonTCGClient;
import ar.edu.utn.frc.tup.piii.dtos.external.CardQuery;
import ar.edu.utn.frc.tup.piii.dtos.external.PokemonTcgCardDto;
import ar.edu.utn.frc.tup.piii.services.ICardCacheChainService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Slf4j
@Service
public class CardCacheChainServiceImpl implements ICardCacheChainService {

    private final L1CardCache l1Cache;
    private final L2CardCache l2Cache;
    private final PokemonTCGClient pokemonClient;

    public CardCacheChainServiceImpl(L1CardCache l1Cache, L2CardCache l2Cache, PokemonTCGClient pokemonClient) {
        this.l1Cache = l1Cache;
        this.l2Cache = l2Cache;
        this.pokemonClient = pokemonClient;
    }

    @Override
    public Optional<PokemonTcgCardDto> getCard(String cardId) {
        Optional<PokemonTcgCardDto> l1 = l1Cache.getIfPresent(cardId);
        if (l1.isPresent()) {
            log.debug("L1 hit card={}", cardId);
            return l1;
        }

        Optional<PokemonTcgCardDto> l2 = l2Cache.getFromDB(cardId);
        if (l2.isPresent()) {
            log.debug("L2 hit card={} — warming L1", cardId);
            l1Cache.put(cardId, l2.get());
            return l2;
        }

        log.debug("Full miss — fetching from API card={}", cardId);
        Optional<PokemonTcgCardDto> l3 = fetchFromAPI(cardId);
        l3.ifPresent(dto -> {
            l2Cache.putToDB(cardId, dto, null);
            l1Cache.put(cardId, dto);
        });
        return l3;
    }

    @Override
    public List<PokemonTcgCardDto> searchCards(CardQuery query) {
        List<PokemonTcgCardDto> l2 = l2Cache.searchByName(query.name());
        if (!l2.isEmpty()) {
            return l2;
        }
        return searchInAPI(query);
    }

    @Override
    public List<PokemonTcgCardDto> getCardsBySet(String setCode) {
        List<PokemonTcgCardDto> l2 = l2Cache.findBySetCode(setCode);
        if (!l2.isEmpty()) {
            return l2;
        }
        List<PokemonTcgCardDto> apiResult = pokemonClient.getCardsBySet(setCode);
        apiResult.forEach(dto -> l2Cache.putToDB(dto.id(), dto, null));
        return apiResult;
    }

    @Override
    public Optional<PokemonTcgCardDto> fetchFromAPI(String cardId) {
        return pokemonClient.getCardById(cardId);
    }

    @Override
    public List<PokemonTcgCardDto> searchInAPI(CardQuery query) {
        return pokemonClient.searchCards(query);
    }

    @Override
    public Map<String, PokemonTcgCardDto> bulkFetchAPI(List<String> cardIds) {
        List<CompletableFuture<Map.Entry<String, Optional<PokemonTcgCardDto>>>> futures =
                cardIds.stream()
                        .map(id -> CompletableFuture.supplyAsync(
                                () -> Map.entry(id, fetchFromAPI(id))
                        ))
                        .toList();

        return futures.stream()
                .map(CompletableFuture::join)
                .filter(e -> e.getValue().isPresent())
                .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().get()));
    }
}
