package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.pack.PackHistoryEntryDto;
import ar.edu.utn.frc.tup.piii.dtos.pack.PackOpenResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.response.CardResponseDto;
import ar.edu.utn.frc.tup.piii.entities.PackEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerCollectionEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerEntity;
import ar.edu.utn.frc.tup.piii.enums.PackType;
import ar.edu.utn.frc.tup.piii.exception.InsufficientCreditsException;
import ar.edu.utn.frc.tup.piii.repositories.PackRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerCollectionRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.CardCacheService;
import ar.edu.utn.frc.tup.piii.services.PackService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PackServiceImpl implements PackService {

    static final int WELCOME_CARD_COUNT  = 10;
    static final int LEVEL_UP_CARD_COUNT = 5;
    static final int FREE_CARD_COUNT     = 5;
    static final int BASIC_CARD_COUNT    = 5;
    static final int ADVANCED_CARD_COUNT = 10;

    static final int BASIC_PRICE    = 100;
    static final int ADVANCED_PRICE = 175;

    private static final Map<PackType, Integer> CARD_COUNT_BY_TYPE = Map.of(
            PackType.WELCOME,  WELCOME_CARD_COUNT,
            PackType.LEVEL_UP, LEVEL_UP_CARD_COUNT,
            PackType.FREE,     FREE_CARD_COUNT,
            PackType.BASIC,    BASIC_CARD_COUNT,
            PackType.ADVANCED, ADVANCED_CARD_COUNT
    );

    private static final Map<PackType, Integer> PRICE_BY_TYPE = Map.of(
            PackType.BASIC,    BASIC_PRICE,
            PackType.ADVANCED, ADVANCED_PRICE
    );

    private final PackRepository packRepository;
    private final PlayerCollectionRepository playerCollectionRepository;
    private final PlayerRepository playerRepository;
    private final CardCacheService cardCacheService;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public PackOpenResponseDto openPack(UUID playerId, PackType packType) {
        int count = CARD_COUNT_BY_TYPE.get(packType);

        List<CardResponseDto> pool = cardCacheService.searchCards(null, null, null, null, 0, Integer.MAX_VALUE);
        List<CardResponseDto> selected = selectRandom(pool, count);

        addCardsToCollection(playerId, selected);

        PackEntity pack = PackEntity.builder()
                .playerId(playerId)
                .packType(packType)
                .cardsObtained(serializeCardIds(selected))
                .build();
        PackEntity saved = packRepository.save(pack);

        return new PackOpenResponseDto(saved.getId(), saved.getPackType(), selected, saved.getOpenedAt());
    }

    @Override
    @Transactional
    public PackOpenResponseDto purchasePack(UUID playerId, PackType packType) {
        if (packType != PackType.BASIC && packType != PackType.ADVANCED) {
            throw new IllegalArgumentException("Pack type " + packType + " is not available for purchase");
        }

        int price = PRICE_BY_TYPE.get(packType);
        PlayerEntity player = playerRepository.findById(playerId)
                .orElseThrow(() -> new UsernameNotFoundException("Player not found with id=" + playerId));

        if (player.getCredits() < price) {
            throw new InsufficientCreditsException(price, player.getCredits());
        }

        player.setCredits(player.getCredits() - price);
        playerRepository.save(player);

        return openPack(playerId, packType);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PackHistoryEntryDto> getHistory(UUID playerId) {
        return packRepository.findByPlayerIdOrderByOpenedAtDesc(playerId).stream()
                .map(this::toHistoryEntry)
                .toList();
    }

    // --- private helpers ---

    private List<CardResponseDto> selectRandom(List<CardResponseDto> pool, int count) {
        List<CardResponseDto> shuffled = new ArrayList<>(pool);
        Collections.shuffle(shuffled);
        // if the pool is smaller than requested (should not happen with XY1), return what's available
        return shuffled.subList(0, Math.min(count, shuffled.size()));
    }

    private void addCardsToCollection(UUID playerId, List<CardResponseDto> cards) {
        for (CardResponseDto card : cards) {
            playerCollectionRepository.findByPlayerIdAndCardId(playerId, card.id())
                    .ifPresentOrElse(
                            entry -> {
                                entry.setQuantity(entry.getQuantity() + 1);
                                playerCollectionRepository.save(entry);
                            },
                            () -> playerCollectionRepository.save(
                                    PlayerCollectionEntity.builder()
                                            .playerId(playerId)
                                            .cardId(card.id())
                                            .quantity(1)
                                            .build()
                            )
                    );
        }
    }

    private String serializeCardIds(List<CardResponseDto> cards) {
        try {
            return objectMapper.writeValueAsString(cards.stream().map(CardResponseDto::id).toList());
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize card IDs", e);
        }
    }

    private List<CardResponseDto> resolveCards(String cardsObtainedJson) {
        try {
            List<String> ids = objectMapper.readValue(cardsObtainedJson,
                    objectMapper.getTypeFactory().constructCollectionType(List.class, String.class));
            return ids.stream()
                    .flatMap(id -> cardCacheService.findCardById(id).stream())
                    .toList();
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to deserialize card IDs from pack history", e);
        }
    }

    private PackHistoryEntryDto toHistoryEntry(PackEntity pack) {
        return new PackHistoryEntryDto(
                pack.getId(),
                pack.getPackType(),
                resolveCards(pack.getCardsObtained()),
                pack.getOpenedAt()
        );
    }
}
