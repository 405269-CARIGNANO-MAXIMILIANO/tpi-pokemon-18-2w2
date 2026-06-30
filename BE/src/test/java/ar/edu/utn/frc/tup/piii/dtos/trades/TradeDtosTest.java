package ar.edu.utn.frc.tup.piii.dtos.trades;

import ar.edu.utn.frc.tup.piii.enums.TradeStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class TradeDtosTest {

    // ─── TradeCardDto ────────────────────────────────────────────────────────────

    @Test
    void tradeCardDto_constructorAndAccessors() {
        TradeCardDto dto = new TradeCardDto("id1", "Pikachu", "http://img.com/pika.png");
        assertThat(dto.id()).isEqualTo("id1");
        assertThat(dto.name()).isEqualTo("Pikachu");
        assertThat(dto.imageUrl()).isEqualTo("http://img.com/pika.png");
    }

    @Test
    void tradeCardDto_equalsAndHashCode() {
        TradeCardDto a = new TradeCardDto("id1", "Pikachu", "url");
        TradeCardDto b = new TradeCardDto("id1", "Pikachu", "url");
        TradeCardDto c = new TradeCardDto("id2", "Charmander", "url2");

        assertThat(a).isEqualTo(b);
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
        assertThat(a).isNotEqualTo(c);
    }

    @Test
    void tradeCardDto_toString_containsFields() {
        TradeCardDto dto = new TradeCardDto("id1", "Pikachu", "url");
        String str = dto.toString();
        assertThat(str).contains("id1").contains("Pikachu").contains("url");
    }

    @Test
    void tradeCardDto_nullFields() {
        TradeCardDto dto = new TradeCardDto(null, null, null);
        assertThat(dto.id()).isNull();
        assertThat(dto.name()).isNull();
        assertThat(dto.imageUrl()).isNull();
    }

    // ─── CreateTradeRequest ──────────────────────────────────────────────────────

    @Test
    void createTradeRequest_noArgsConstructor() {
        CreateTradeRequest req = new CreateTradeRequest();
        assertThat(req.getOfferedCardId()).isNull();
        assertThat(req.getRequestedCardId()).isNull();
    }

    @Test
    void createTradeRequest_allArgsConstructor() {
        CreateTradeRequest req = new CreateTradeRequest("card-A", "card-B");
        assertThat(req.getOfferedCardId()).isEqualTo("card-A");
        assertThat(req.getRequestedCardId()).isEqualTo("card-B");
    }

    @Test
    void createTradeRequest_builder() {
        CreateTradeRequest req = CreateTradeRequest.builder()
                .offeredCardId("offered")
                .requestedCardId("requested")
                .build();
        assertThat(req.getOfferedCardId()).isEqualTo("offered");
        assertThat(req.getRequestedCardId()).isEqualTo("requested");
    }

    @Test
    void createTradeRequest_setters() {
        CreateTradeRequest req = new CreateTradeRequest();
        req.setOfferedCardId("card-X");
        req.setRequestedCardId("card-Y");
        assertThat(req.getOfferedCardId()).isEqualTo("card-X");
        assertThat(req.getRequestedCardId()).isEqualTo("card-Y");
    }

    @Test
    void createTradeRequest_equalsAndHashCode() {
        CreateTradeRequest a = new CreateTradeRequest("A", "B");
        CreateTradeRequest b = new CreateTradeRequest("A", "B");
        CreateTradeRequest c = new CreateTradeRequest("X", "Y");

        assertThat(a).isEqualTo(b);
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
        assertThat(a).isNotEqualTo(c);
    }

    @Test
    void createTradeRequest_toString_containsFields() {
        CreateTradeRequest req = new CreateTradeRequest("offered-id", "requested-id");
        String str = req.toString();
        assertThat(str).contains("offered-id").contains("requested-id");
    }

    // ─── TradeResponse ───────────────────────────────────────────────────────────

    @Test
    void tradeResponse_constructorAndAccessors() {
        UUID id = UUID.randomUUID();
        UUID offererId = UUID.randomUUID();
        UUID receiverId = UUID.randomUUID();
        TradeCardDto offered = new TradeCardDto("o1", "Pikachu", "urlA");
        TradeCardDto requested = new TradeCardDto("r1", "Charizard", "urlB");
        LocalDateTime created = LocalDateTime.now();
        LocalDateTime resolved = LocalDateTime.now().plusHours(1);

        TradeResponse response = new TradeResponse(
                id, offererId, receiverId, offered, requested,
                TradeStatus.OPEN, created, resolved);

        assertThat(response.id()).isEqualTo(id);
        assertThat(response.offererId()).isEqualTo(offererId);
        assertThat(response.receiverId()).isEqualTo(receiverId);
        assertThat(response.offeredCard()).isEqualTo(offered);
        assertThat(response.requestedCard()).isEqualTo(requested);
        assertThat(response.status()).isEqualTo(TradeStatus.OPEN);
        assertThat(response.createdAt()).isEqualTo(created);
        assertThat(response.resolvedAt()).isEqualTo(resolved);
    }

    @Test
    void tradeResponse_allStatusValues() {
        UUID id = UUID.randomUUID();
        for (TradeStatus status : TradeStatus.values()) {
            TradeResponse r = new TradeResponse(id, null, null, null, null, status, null, null);
            assertThat(r.status()).isEqualTo(status);
        }
    }

    @Test
    void tradeResponse_equalsAndHashCode() {
        UUID id = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        TradeCardDto card = new TradeCardDto("c1", "Bulbasaur", "url");

        TradeResponse a = new TradeResponse(id, null, null, card, card, TradeStatus.OPEN, now, null);
        TradeResponse b = new TradeResponse(id, null, null, card, card, TradeStatus.OPEN, now, null);

        assertThat(a).isEqualTo(b);
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
    }

    @Test
    void tradeResponse_toString_containsId() {
        UUID id = UUID.randomUUID();
        TradeResponse r = new TradeResponse(id, null, null, null, null, TradeStatus.CANCELLED, null, null);
        assertThat(r.toString()).contains(id.toString());
    }

    @Test
    void tradeResponse_nullableFields() {
        TradeResponse r = new TradeResponse(null, null, null, null, null, null, null, null);
        assertThat(r.id()).isNull();
        assertThat(r.resolvedAt()).isNull();
    }

    // ─── TradeListResponse ───────────────────────────────────────────────────────

    @Test
    void tradeListResponse_withTrades() {
        TradeCardDto card = new TradeCardDto("c1", "Squirtle", "url");
        TradeResponse trade = new TradeResponse(UUID.randomUUID(), null, null, card, card,
                TradeStatus.COMPLETED, LocalDateTime.now(), LocalDateTime.now());

        TradeListResponse listResponse = new TradeListResponse(List.of(trade));

        assertThat(listResponse.trades()).hasSize(1);
        assertThat(listResponse.trades().get(0)).isEqualTo(trade);
    }

    @Test
    void tradeListResponse_emptyList() {
        TradeListResponse listResponse = new TradeListResponse(List.of());
        assertThat(listResponse.trades()).isEmpty();
    }

    @Test
    void tradeListResponse_equalsAndHashCode() {
        List<TradeResponse> trades = List.of();
        TradeListResponse a = new TradeListResponse(trades);
        TradeListResponse b = new TradeListResponse(trades);

        assertThat(a).isEqualTo(b);
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
    }

    @Test
    void tradeListResponse_toString_containsTrades() {
        TradeListResponse listResponse = new TradeListResponse(List.of());
        assertThat(listResponse.toString()).contains("trades");
    }

    @Test
    void tradeListResponse_nullTrades() {
        TradeListResponse listResponse = new TradeListResponse(null);
        assertThat(listResponse.trades()).isNull();
    }
}
