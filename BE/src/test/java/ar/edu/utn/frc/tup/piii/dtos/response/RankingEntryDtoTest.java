package ar.edu.utn.frc.tup.piii.dtos.response;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("RankingEntryDto")
class RankingEntryDtoTest {

    private static final UUID PLAYER_ID = UUID.randomUUID();

    @Test
    @DisplayName("record constructor and accessors")
    void recordConstructorAndAccessors() {
        RankingEntryDto dto = new RankingEntryDto(1, PLAYER_ID, "ash", "http://avatar.url", 1500, "Diamond", 30, 10);

        assertThat(dto.position()).isEqualTo(1);
        assertThat(dto.playerId()).isEqualTo(PLAYER_ID);
        assertThat(dto.username()).isEqualTo("ash");
        assertThat(dto.avatarUrl()).isEqualTo("http://avatar.url");
        assertThat(dto.elo()).isEqualTo(1500);
        assertThat(dto.rankName()).isEqualTo("Diamond");
        assertThat(dto.wins()).isEqualTo(30);
        assertThat(dto.losses()).isEqualTo(10);
    }

    @Test
    @DisplayName("equals: equal records")
    void equalsEqual() {
        RankingEntryDto a = new RankingEntryDto(1, PLAYER_ID, "ash", "url", 1500, "Diamond", 30, 10);
        RankingEntryDto b = new RankingEntryDto(1, PLAYER_ID, "ash", "url", 1500, "Diamond", 30, 10);
        assertThat(a).isEqualTo(b);
    }

    @Test
    @DisplayName("equals: different position")
    void equalsDifferentPosition() {
        RankingEntryDto a = new RankingEntryDto(1, PLAYER_ID, "ash", "url", 1500, "Diamond", 30, 10);
        RankingEntryDto b = new RankingEntryDto(2, PLAYER_ID, "ash", "url", 1500, "Diamond", 30, 10);
        assertThat(a).isNotEqualTo(b);
    }

    @Test
    @DisplayName("equals: different username")
    void equalsDifferentUsername() {
        RankingEntryDto a = new RankingEntryDto(1, PLAYER_ID, "ash", "url", 1500, "Diamond", 30, 10);
        RankingEntryDto b = new RankingEntryDto(1, PLAYER_ID, "misty", "url", 1500, "Diamond", 30, 10);
        assertThat(a).isNotEqualTo(b);
    }

    @Test
    @DisplayName("equals: different elo")
    void equalsDifferentElo() {
        RankingEntryDto a = new RankingEntryDto(1, PLAYER_ID, "ash", "url", 1500, "Diamond", 30, 10);
        RankingEntryDto b = new RankingEntryDto(1, PLAYER_ID, "ash", "url", 1600, "Diamond", 30, 10);
        assertThat(a).isNotEqualTo(b);
    }

    @Test
    @DisplayName("equals: different wins")
    void equalsDifferentWins() {
        RankingEntryDto a = new RankingEntryDto(1, PLAYER_ID, "ash", "url", 1500, "Diamond", 30, 10);
        RankingEntryDto b = new RankingEntryDto(1, PLAYER_ID, "ash", "url", 1500, "Diamond", 31, 10);
        assertThat(a).isNotEqualTo(b);
    }

    @Test
    @DisplayName("equals: null")
    void equalsNull() {
        RankingEntryDto a = new RankingEntryDto(1, PLAYER_ID, "ash", "url", 1500, "Diamond", 30, 10);
        assertThat(a).isNotEqualTo(null);
    }

    @Test
    @DisplayName("hashCode: consistent")
    void hashCodeConsistent() {
        RankingEntryDto a = new RankingEntryDto(1, PLAYER_ID, "ash", "url", 1500, "Diamond", 30, 10);
        RankingEntryDto b = new RankingEntryDto(1, PLAYER_ID, "ash", "url", 1500, "Diamond", 30, 10);
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
    }

    @Test
    @DisplayName("toString: contains username and position")
    void toStringContainsFields() {
        RankingEntryDto dto = new RankingEntryDto(1, PLAYER_ID, "ash", "url", 1500, "Diamond", 30, 10);
        assertThat(dto.toString()).contains("ash").contains("1");
    }
}
