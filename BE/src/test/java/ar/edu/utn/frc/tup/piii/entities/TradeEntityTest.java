package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.TradeStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class TradeEntityTest {

    @Test
    void builder_setsAllFields() {
        UUID id = UUID.randomUUID();
        UUID offererId = UUID.randomUUID();
        UUID receiverId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        TradeEntity entity = TradeEntity.builder()
                .id(id)
                .offererId(offererId)
                .receiverId(receiverId)
                .offeredCardId("xy1-1")
                .requestedCardId("sm1-5")
                .status(TradeStatus.OPEN)
                .createdAt(now)
                .resolvedAt(now)
                .build();

        assertThat(entity.getId()).isEqualTo(id);
        assertThat(entity.getOffererId()).isEqualTo(offererId);
        assertThat(entity.getReceiverId()).isEqualTo(receiverId);
        assertThat(entity.getOfferedCardId()).isEqualTo("xy1-1");
        assertThat(entity.getRequestedCardId()).isEqualTo("sm1-5");
        assertThat(entity.getStatus()).isEqualTo(TradeStatus.OPEN);
        assertThat(entity.getCreatedAt()).isEqualTo(now);
        assertThat(entity.getResolvedAt()).isEqualTo(now);
    }

    @Test
    void noArgsConstructor_works() {
        TradeEntity entity = new TradeEntity();
        assertThat(entity.getId()).isNull();
        assertThat(entity.getStatus()).isNull();
    }

    @Test
    void settersWork() {
        TradeEntity entity = new TradeEntity();
        UUID id = UUID.randomUUID();
        entity.setId(id);
        entity.setStatus(TradeStatus.COMPLETED);
        entity.setReceiverId(UUID.randomUUID());

        assertThat(entity.getId()).isEqualTo(id);
        assertThat(entity.getStatus()).isEqualTo(TradeStatus.COMPLETED);
        assertThat(entity.getReceiverId()).isNotNull();
    }

    @Test
    void onCreate_setsCreatedAt_whenNull() {
        TradeEntity entity = new TradeEntity();
        assertThat(entity.getCreatedAt()).isNull();
        entity.onCreate();
        assertThat(entity.getCreatedAt()).isNotNull();
        assertThat(entity.getCreatedAt()).isBeforeOrEqualTo(LocalDateTime.now());
    }

    @Test
    void onCreate_setsStatus_whenNull() {
        TradeEntity entity = new TradeEntity();
        assertThat(entity.getStatus()).isNull();
        entity.onCreate();
        assertThat(entity.getStatus()).isEqualTo(TradeStatus.OPEN);
    }

    @Test
    void onCreate_doesNotOverwrite_createdAt_whenAlreadySet() {
        LocalDateTime fixed = LocalDateTime.of(2024, 1, 1, 0, 0);
        TradeEntity entity = new TradeEntity();
        entity.setCreatedAt(fixed);
        entity.onCreate();
        assertThat(entity.getCreatedAt()).isEqualTo(fixed);
    }

    @Test
    void onCreate_doesNotOverwrite_status_whenAlreadySet() {
        TradeEntity entity = new TradeEntity();
        entity.setStatus(TradeStatus.CANCELLED);
        entity.onCreate();
        assertThat(entity.getStatus()).isEqualTo(TradeStatus.CANCELLED);
    }
}
