package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.pack.PackHistoryEntryDto;
import ar.edu.utn.frc.tup.piii.dtos.pack.PackOpenResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.pack.PendingPackDto;
import ar.edu.utn.frc.tup.piii.dtos.response.CardResponseDto;
import ar.edu.utn.frc.tup.piii.entities.PackEntity;
import ar.edu.utn.frc.tup.piii.entities.PlayerCollectionEntity;
import ar.edu.utn.frc.tup.piii.enums.PackStatus;
import ar.edu.utn.frc.tup.piii.enums.PackType;
import ar.edu.utn.frc.tup.piii.exception.FreePackNotAvailableException;
import ar.edu.utn.frc.tup.piii.exception.PackNotFoundException;
import ar.edu.utn.frc.tup.piii.repositories.PackRepository;
import ar.edu.utn.frc.tup.piii.repositories.PlayerCollectionRepository;
import ar.edu.utn.frc.tup.piii.enums.MissionActionTypeEnum;
import ar.edu.utn.frc.tup.piii.events.MissionActionEvent;
import ar.edu.utn.frc.tup.piii.services.CardCacheService;
import ar.edu.utn.frc.tup.piii.services.FreePackCooldownService;
import ar.edu.utn.frc.tup.piii.services.PackService;
import ar.edu.utn.frc.tup.piii.services.PlayerService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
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
    private final PlayerService playerService;
    private final CardCacheService cardCacheService;
    private final FreePackCooldownService freePackCooldownService;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public PendingPackDto createPendingPack(UUID playerId, PackType packType) {
        PackEntity pack = PackEntity.builder()
                .playerId(playerId)
                .packType(packType)
                .status(PackStatus.PENDING)
                .build();
        PackEntity saved = packRepository.save(pack);
        return toPendingDto(saved);
    }

    @Override
    @Transactional
    public PendingPackDto claimFreePack(UUID playerId) {
        if (!freePackCooldownService.canClaimFreePack(playerId)) {
            long minutes = freePackCooldownService.getStatus(playerId).minutesRemaining();
            log.warn("Intento de reclamar sobre gratis denegado — player={} minutosRestantes={}", playerId, minutes);
            throw new FreePackNotAvailableException(minutes);
        }
        PendingPackDto pending = createPendingPack(playerId, PackType.FREE);
        // cooldown is registered after the pack is persisted to avoid consuming it on failure
        freePackCooldownService.registerClaim(playerId);
        log.info("Sobre gratis reclamado — player={} packId={}", playerId, pending.packId());
        return pending;
    }

    @Override
    @Transactional
    public PendingPackDto purchasePack(UUID playerId, PackType packType) {
        if (packType != PackType.BASIC && packType != PackType.ADVANCED) {
            log.warn("Intento de compra con tipo de sobre inválido — player={} type={}", playerId, packType);
            throw new IllegalArgumentException("Pack type " + packType + " is not available for purchase");
        }

        int price = PRICE_BY_TYPE.get(packType);
        playerService.deductCredits(playerId, price);
        log.info("Sobre comprado — player={} type={} price={}", playerId, packType, price);

        return createPendingPack(playerId, packType);
    }

    @Override
    @Transactional
    public PackOpenResponseDto openPendingPack(UUID playerId, UUID packId) {
        PackEntity pack = packRepository.findById(packId)
                .filter(p -> p.getPlayerId().equals(playerId))
                .orElseThrow(() -> new PackNotFoundException(packId, playerId));

        if (pack.getStatus() == PackStatus.OPENED) {
            log.warn("Intento de abrir sobre ya abierto — player={} packId={}", playerId, packId);
            throw new IllegalStateException("Pack with id=" + packId + " has already been opened");
        }

        int count = CARD_COUNT_BY_TYPE.get(pack.getPackType());
        List<CardResponseDto> pool = cardCacheService.searchCards(null, null, null, null, 0, Integer.MAX_VALUE);
        List<CardResponseDto> selected = selectRandom(pool, count);

        addCardsToCollection(playerId, selected);

        pack.setStatus(PackStatus.OPENED);
        pack.setCardsObtained(serializeCardIds(selected));
        pack.setOpenedAt(LocalDateTime.now());
        packRepository.save(pack);

        log.info("Sobre abierto — player={} packId={} type={} cartas={}", playerId, packId, pack.getPackType(), selected.size());

        eventPublisher.publishEvent(new MissionActionEvent(this, playerId, MissionActionTypeEnum.OPEN_PACK, 1));
        eventPublisher.publishEvent(new MissionActionEvent(this, playerId, MissionActionTypeEnum.COLLECT_CARDS_FROM_PACKS, selected.size()));

        return new PackOpenResponseDto(pack.getId(), pack.getPackType(), selected, pack.getOpenedAt());
    }

    @Override
    @Transactional(readOnly = true)
    public List<PendingPackDto> getPendingPacks(UUID playerId) {
        return packRepository.findByPlayerIdAndStatusOrderByOpenedAtDesc(playerId, PackStatus.PENDING)
                .stream()
                .map(this::toPendingDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PackHistoryEntryDto> getHistory(UUID playerId) {
        return packRepository.findByPlayerIdAndStatusOrderByOpenedAtDesc(playerId, PackStatus.OPENED)
                .stream()
                .map(this::toHistoryEntry)
                .toList();
    }

    // --- private helpers ---

    private List<CardResponseDto> selectRandom(List<CardResponseDto> pool, int count) {
        List<CardResponseDto> shuffled = new ArrayList<>(pool);
        Collections.shuffle(shuffled);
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
            return objectMapper.writeValueAsString(
                    cards.stream().map(CardResponseDto::id).toList());
        } catch (JsonProcessingException e) {
            log.error("Error serializando IDs de cartas — los datos del sobre pueden haberse perdido: {}", e.getMessage(), e);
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

    private PendingPackDto toPendingDto(PackEntity pack) {
        return new PendingPackDto(pack.getId(), pack.getPackType(), pack.getOpenedAt());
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
