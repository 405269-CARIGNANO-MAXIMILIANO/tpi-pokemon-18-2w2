package ar.edu.utn.frc.tup.piii;

import ar.edu.utn.frc.tup.piii.entities.*;
import ar.edu.utn.frc.tup.piii.engine.model.*;
import ar.edu.utn.frc.tup.piii.engine.model.card.*;
import ar.edu.utn.frc.tup.piii.dtos.auth.*;
import ar.edu.utn.frc.tup.piii.dtos.deck.*;
import ar.edu.utn.frc.tup.piii.dtos.response.*;
import ar.edu.utn.frc.tup.piii.dtos.common.*;
import ar.edu.utn.frc.tup.piii.dtos.trades.*;
import ar.edu.utn.frc.tup.piii.enums.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class BoilerplateCoverageTest {

    private <T> void assertLombokProperties(T a, T b, T c) {
        // reflexive
        assertEquals(a, a);
        // equals
        assertEquals(a, b);
        // hashCode
        assertEquals(a.hashCode(), b.hashCode());
        // null
        assertNotEquals(null, a);
        // different class
        assertNotEquals("string", a);
        // different values
        if (c != null) {
            assertNotEquals(a, c);
            assertNotEquals(c, a);
        }
        // toString
        assertNotNull(a.toString());
        assertFalse(a.toString().isEmpty());
    }

    private <T> void assertNonLombokProperties(T a) {
        assertEquals(a, a);
        assertNotEquals(null, a);
        assertNotEquals("string", a);
        assertNotNull(a.toString());
        assertFalse(a.toString().isEmpty());
    }

    @Test
    void testGameEntity() {
        UUID id = UUID.randomUUID();
        GameEntity a = GameEntity.builder()
                .id(id)
                .player1Id(id)
                .player2Id(id)
                .gameState(GameStatusEnum.WAITING)
                .turnNumber(1)
                .build();

        GameEntity b = GameEntity.builder()
                .id(id)
                .player1Id(id)
                .player2Id(id)
                .gameState(GameStatusEnum.WAITING)
                .turnNumber(1)
                .build();

        GameEntity c = GameEntity.builder()
                .id(id)
                .player1Id(id)
                .player2Id(UUID.randomUUID())
                .gameState(GameStatusEnum.ACTIVE)
                .turnNumber(2)
                .build();

        assertLombokProperties(a, b, c);
    }

    @Test
    void testPlayerEntity() {
        UUID id = UUID.randomUUID();
        PlayerEntity a = PlayerEntity.builder()
                .id(id)
                .username("u")
                .email("e")
                .elo(100)
                .build();

        PlayerEntity b = PlayerEntity.builder()
                .id(id)
                .username("u")
                .email("e")
                .elo(100)
                .build();

        PlayerEntity c = PlayerEntity.builder()
                .id(id)
                .username("diff")
                .email("diff")
                .elo(200)
                .build();

        assertLombokProperties(a, b, c);
    }

    @Test
    void testCardCacheEntity() {
        CardCacheEntity a = new CardCacheEntity();
        a.setCardId("1");
        a.setCardData("d");
        a.setEtag("e");

        CardCacheEntity b = new CardCacheEntity();
        b.setCardId("1");
        b.setCardData("d");
        b.setEtag("e");

        CardCacheEntity c = new CardCacheEntity();
        c.setCardId("2");
        c.setCardData("diff");
        c.setEtag("diff");

        assertLombokProperties(a, b, c);
    }

    @Test
    void testStateSnapshotEntity() {
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        StateSnapshotEntity a = new StateSnapshotEntity();
        a.setId(id1);
        a.setGameId(id1);
        a.setStateData("d");

        StateSnapshotEntity b = new StateSnapshotEntity();
        b.setId(id1);
        b.setGameId(id1);
        b.setStateData("d");

        StateSnapshotEntity c = new StateSnapshotEntity();
        c.setId(id2);
        c.setGameId(id2);
        c.setStateData("diff");

        assertLombokProperties(a, b, c);
    }

    @Test
    void testDeckEntity() {
        UUID id = UUID.randomUUID();
        DeckEntity a = DeckEntity.builder()
                .id(id)
                .name("n")
                .cards(List.of("1"))
                .build();

        DeckEntity b = DeckEntity.builder()
                .id(id)
                .name("n")
                .cards(List.of("1"))
                .build();

        DeckEntity c = DeckEntity.builder()
                .id(id)
                .name("diff")
                .cards(List.of("2"))
                .build();

        assertLombokProperties(a, b, c);
    }

    @Test
    void testGameEventEntity() {
        UUID id = UUID.randomUUID();
        GameEventEntity a = GameEventEntity.builder()
                .id(id)
                .gameId(id)
                .eventType(EventTypeEnum.GAME_CREATED)
                .build();

        GameEventEntity b = GameEventEntity.builder()
                .id(id)
                .gameId(id)
                .eventType(EventTypeEnum.GAME_CREATED)
                .build();

        GameEventEntity c = GameEventEntity.builder()
                .id(UUID.randomUUID())
                .gameId(id)
                .eventType(EventTypeEnum.TRAINER_PLAYED)
                .build();

        assertLombokProperties(a, b, c);
    }

    @Test
    void testCoinTossAuditEntity() {
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        CoinTossAuditEntity a = new CoinTossAuditEntity();
        a.setId(id1);
        a.setGameId(id1);
        a.setResult("heads");

        CoinTossAuditEntity b = new CoinTossAuditEntity();
        b.setId(id1);
        b.setGameId(id1);
        b.setResult("heads");

        CoinTossAuditEntity c = new CoinTossAuditEntity();
        c.setId(id2);
        c.setGameId(id2);
        c.setResult("tails");

        assertLombokProperties(a, b, c);
    }

    @Test
    void testTradeEntity() {
        UUID id = UUID.randomUUID();
        TradeEntity a = TradeEntity.builder()
                .id(id)
                .status(TradeStatus.OPEN)
                .build();

        assertNonLombokProperties(a);
    }

    @Test
    void testPackEntity() {
        UUID id = UUID.randomUUID();
        PackEntity a = PackEntity.builder()
                .id(id)
                .playerId(id)
                .packType(PackType.WELCOME)
                .build();

        assertNonLombokProperties(a);
    }

    @Test
    void testPlayerMissionEntity() {
        UUID id = UUID.randomUUID();
        PlayerEntity player1 = PlayerEntity.builder().id(UUID.randomUUID()).username("p1").build();
        PlayerMissionEntity a = PlayerMissionEntity.builder()
                .id(id)
                .player(player1)
                .currentProgress(1)
                .build();

        assertNonLombokProperties(a);
    }

    @Test
    void testPlayerMissionBonusEntity() {
        UUID id = UUID.randomUUID();
        PlayerEntity player1 = PlayerEntity.builder().id(UUID.randomUUID()).username("p1").build();
        PlayerMissionBonusEntity a = PlayerMissionBonusEntity.builder()
                .id(id)
                .player(player1)
                .category(MissionCategoryEnum.DAILY)
                .build();

        assertNonLombokProperties(a);
    }

    @Test
    void testMissionsEntity() {
        UUID id1 = UUID.randomUUID();
        MissionsEntity a = MissionsEntity.builder()
                .id(id1)
                .description("n")
                .missionType(MissionType.WIN_BATTLE)
                .completed(true)
                .build();

        assertNonLombokProperties(a);
    }

    @Test
    void testMissionTemplateEntity() {
        UUID id = UUID.randomUUID();
        MissionTemplateEntity a = MissionTemplateEntity.builder()
                .id(id)
                .name("n")
                .targetValue(10)
                .build();

        assertNonLombokProperties(a);
    }

    @Test
    void testFreePackCooldownEntity() {
        UUID id = UUID.randomUUID();
        LocalDateTime time = LocalDateTime.now();
        FreePackCooldownEntity a = FreePackCooldownEntity.builder()
                .playerId(id)
                .lastFreePackAt(time)
                .nextFreePackAt(time)
                .build();

        assertNonLombokProperties(a);
    }

    @Test
    void testVictoryResult() {
        UUID id = UUID.randomUUID();
        VictoryResult a = VictoryResult.builder()
                .winnerId(id)
                .loserId(id)
                .reason(VictoryReasonEnum.PRIZE_CARDS)
                .detail("win")
                .build();

        VictoryResult b = VictoryResult.builder()
                .winnerId(id)
                .loserId(id)
                .reason(VictoryReasonEnum.PRIZE_CARDS)
                .detail("win")
                .build();

        VictoryResult c = VictoryResult.builder()
                .winnerId(id)
                .loserId(UUID.randomUUID())
                .reason(VictoryReasonEnum.EMPTY_DECK)
                .detail("lose")
                .build();

        assertLombokProperties(a, b, c);
    }

    @Test
    void testKnockoutResult() {
        PokemonCard p = mock(PokemonCard.class);
        VictoryResult vr = VictoryResult.builder().build();
        KnockoutResult a = KnockoutResult.builder()
                .defeatedPokemon(p)
                .victoryResult(vr)
                .build();

        KnockoutResult b = KnockoutResult.builder()
                .defeatedPokemon(p)
                .victoryResult(vr)
                .build();

        KnockoutResult c = KnockoutResult.builder()
                .defeatedPokemon(mock(PokemonCard.class))
                .victoryResult(null)
                .build();

        assertLombokProperties(a, b, c);
    }

    @Test
    void testStatusEffectResult() {
        PokemonCard p = mock(PokemonCard.class);
        StatusEffectResult a = StatusEffectResult.builder()
                .pokemon(p)
                .effect(StatusEffectEnum.ASLEEP)
                .wasRemoved(true)
                .build();

        StatusEffectResult b = StatusEffectResult.builder()
                .pokemon(p)
                .effect(StatusEffectEnum.ASLEEP)
                .wasRemoved(true)
                .build();

        StatusEffectResult c = StatusEffectResult.builder()
                .pokemon(mock(PokemonCard.class))
                .effect(StatusEffectEnum.POISONED)
                .wasRemoved(false)
                .build();

        assertLombokProperties(a, b, c);
    }

    @Test
    void testValidationResult() {
        ValidationResult a = ValidationResult.builder()
                .valid(true)
                .errorMessage("ok")
                .build();

        ValidationResult b = ValidationResult.builder()
                .valid(true)
                .errorMessage("ok")
                .build();

        ValidationResult c = ValidationResult.builder()
                .valid(false)
                .errorMessage("err")
                .build();

        assertLombokProperties(a, b, c);
    }

    @Test
    void testDeckValidationResult() {
        DeckValidationResult a = DeckValidationResult.builder()
                .valid(true)
                .issues(List.of())
                .build();

        DeckValidationResult b = DeckValidationResult.builder()
                .valid(true)
                .issues(List.of())
                .build();

        DeckValidationResult c = DeckValidationResult.builder()
                .valid(false)
                .issues(List.of(new ValidationIssue()))
                .build();

        assertLombokProperties(a, b, c);
    }

    @Test
    void testValidationIssue() {
        ValidationIssue a = new ValidationIssue("c", "m");
        ValidationIssue b = new ValidationIssue("c", "m");
        ValidationIssue c = new ValidationIssue("diff", "diff");

        assertLombokProperties(a, b, c);
    }

    @Test
    void testDeckValidationErrorResponse() {
        DeckValidationErrorResponse a = DeckValidationErrorResponse.builder()
                .status(400)
                .message("err")
                .build();

        DeckValidationErrorResponse b = DeckValidationErrorResponse.builder()
                .status(400)
                .message("err")
                .build();

        DeckValidationErrorResponse c = DeckValidationErrorResponse.builder()
                .status(500)
                .message("diff")
                .build();

        assertLombokProperties(a, b, c);
    }

    @Test
    void testAuthResponseDto() {
        AuthResponseDto a = AuthResponseDto.builder()
                .token("t")
                .username("u")
                .build();

        AuthResponseDto b = AuthResponseDto.builder()
                .token("t")
                .username("u")
                .build();

        AuthResponseDto c = AuthResponseDto.builder()
                .token("diff")
                .username("diff")
                .build();

        assertLombokProperties(a, b, c);
    }

    @Test
    void testDeckResponseDto() {
        UUID id = UUID.randomUUID();
        ar.edu.utn.frc.tup.piii.dtos.deck.DeckResponseDto a = ar.edu.utn.frc.tup.piii.dtos.deck.DeckResponseDto.builder()
                .id(id)
                .name("n")
                .build();

        ar.edu.utn.frc.tup.piii.dtos.deck.DeckResponseDto b = ar.edu.utn.frc.tup.piii.dtos.deck.DeckResponseDto.builder()
                .id(id)
                .name("n")
                .build();

        ar.edu.utn.frc.tup.piii.dtos.deck.DeckResponseDto c = ar.edu.utn.frc.tup.piii.dtos.deck.DeckResponseDto.builder()
                .id(id)
                .name("diff")
                .build();

        assertLombokProperties(a, b, c);
    }

    @Test
    void testDeckResponseDtoRecord() {
        UUID id = UUID.randomUUID();
        ar.edu.utn.frc.tup.piii.dtos.response.DeckResponseDto a = new ar.edu.utn.frc.tup.piii.dtos.response.DeckResponseDto(id, "n", 60, 2, true, List.of());
        ar.edu.utn.frc.tup.piii.dtos.response.DeckResponseDto b = new ar.edu.utn.frc.tup.piii.dtos.response.DeckResponseDto(id, "n", 60, 2, true, List.of());
        ar.edu.utn.frc.tup.piii.dtos.response.DeckResponseDto c = new ar.edu.utn.frc.tup.piii.dtos.response.DeckResponseDto(id, "diff", 60, 2, true, List.of());

        assertLombokProperties(a, b, c);
    }

    @Test
    void testStateSnapshotResponseDto() {
        StateSnapshotResponseDto a = StateSnapshotResponseDto.builder()
                .snapshotId(UUID.randomUUID())
                .gameId(UUID.randomUUID())
                .build();

        StateSnapshotResponseDto b = StateSnapshotResponseDto.builder()
                .snapshotId(a.getSnapshotId())
                .gameId(a.getGameId())
                .build();

        StateSnapshotResponseDto c = StateSnapshotResponseDto.builder()
                .snapshotId(UUID.randomUUID())
                .gameId(UUID.randomUUID())
                .build();

        assertLombokProperties(a, b, c);
    }

    @Test
    void testRegisterRequestDto() {
        RegisterRequestDto a = new RegisterRequestDto("u", "p", "e");
        RegisterRequestDto b = new RegisterRequestDto("u", "p", "e");
        RegisterRequestDto c = new RegisterRequestDto("diff", "p", "e");

        assertLombokProperties(a, b, c);
    }

    @Test
    void testLoginRequestDto() {
        LoginRequestDto a = new LoginRequestDto("u", "p");
        LoginRequestDto b = new LoginRequestDto("u", "p");
        LoginRequestDto c = new LoginRequestDto("diff", "p");

        assertLombokProperties(a, b, c);
    }

    @Test
    void testChangePasswordRequestDto() {
        ChangePasswordRequestDto a = new ChangePasswordRequestDto("old", "new");
        ChangePasswordRequestDto b = new ChangePasswordRequestDto("old", "new");
        ChangePasswordRequestDto c = new ChangePasswordRequestDto("diff", "new");

        assertLombokProperties(a, b, c);
    }

    @Test
    void testUpdateDeckRequestDto() {
        UpdateDeckRequestDto a = new UpdateDeckRequestDto("n", List.of("1"));
        UpdateDeckRequestDto b = new UpdateDeckRequestDto("n", List.of("1"));
        UpdateDeckRequestDto c = new UpdateDeckRequestDto("diff", List.of("1"));

        assertLombokProperties(a, b, c);
    }

    @Test
    void testCreateDeckRequestDto() {
        CreateDeckRequestDto a = new CreateDeckRequestDto("n", List.of("1"));
        CreateDeckRequestDto b = new CreateDeckRequestDto("n", List.of("1"));
        CreateDeckRequestDto c = new CreateDeckRequestDto("diff", List.of("1"));

        assertLombokProperties(a, b, c);
    }

    @Test
    void testDistributionStatsDto() {
        DistributionStatsDto a = new DistributionStatsDto(1, 1, 1, 1.0, 1.0, 1.0);
        DistributionStatsDto b = new DistributionStatsDto(1, 1, 1, 1.0, 1.0, 1.0);
        DistributionStatsDto c = new DistributionStatsDto(2, 1, 1, 1.0, 1.0, 1.0);

        assertLombokProperties(a, b, c);
    }

    @Test
    void testApiResponse() {
        ApiResponse.Meta meta1 = new ApiResponse.Meta("ts1");
        ApiResponse.Meta meta2 = new ApiResponse.Meta("ts2");
        ApiResponse<String> a = new ApiResponse<>("data", meta1);
        ApiResponse<String> b = new ApiResponse<>("data", meta1);
        ApiResponse<String> c = new ApiResponse<>("diff", meta2);

        assertLombokProperties(a, b, c);
        assertLombokProperties(a.getMeta(), b.getMeta(), c.getMeta());
    }

    @Test
    void testCreateTradeRequest() {
        CreateTradeRequest a = new CreateTradeRequest("c", "o");
        CreateTradeRequest b = new CreateTradeRequest("c", "o");
        CreateTradeRequest c = new CreateTradeRequest("diff", "o");

        assertLombokProperties(a, b, c);
    }
}
