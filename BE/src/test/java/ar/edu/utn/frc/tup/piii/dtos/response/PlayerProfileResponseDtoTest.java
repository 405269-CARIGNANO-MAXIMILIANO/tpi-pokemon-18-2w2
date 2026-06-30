package ar.edu.utn.frc.tup.piii.dtos.response;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("PlayerProfileResponseDto")
class PlayerProfileResponseDtoTest {

    private static final UUID ID = UUID.randomUUID();
    private static final LocalDateTime NOW = LocalDateTime.of(2024, 1, 1, 0, 0);

    @Test
    @DisplayName("record constructor and accessors")
    void recordConstructorAndAccessors() {
        PlayerProfileResponseDto dto = new PlayerProfileResponseDto(
                ID, "ash", "ash@pokemon.com", "http://avatar.url", NOW, 1200, "Gold", 500);

        assertThat(dto.id()).isEqualTo(ID);
        assertThat(dto.username()).isEqualTo("ash");
        assertThat(dto.email()).isEqualTo("ash@pokemon.com");
        assertThat(dto.avatarUrl()).isEqualTo("http://avatar.url");
        assertThat(dto.createdAt()).isEqualTo(NOW);
        assertThat(dto.elo()).isEqualTo(1200);
        assertThat(dto.rankName()).isEqualTo("Gold");
        assertThat(dto.credits()).isEqualTo(500);
    }

    @Test
    @DisplayName("equals: equal records")
    void equalsEqual() {
        PlayerProfileResponseDto a = new PlayerProfileResponseDto(
                ID, "ash", "ash@p.com", "url", NOW, 1200, "Gold", 500);
        PlayerProfileResponseDto b = new PlayerProfileResponseDto(
                ID, "ash", "ash@p.com", "url", NOW, 1200, "Gold", 500);
        assertThat(a).isEqualTo(b);
    }

    @Test
    @DisplayName("equals: different elo")
    void equalsDifferentElo() {
        PlayerProfileResponseDto a = new PlayerProfileResponseDto(
                ID, "ash", "ash@p.com", "url", NOW, 1200, "Gold", 500);
        PlayerProfileResponseDto b = new PlayerProfileResponseDto(
                ID, "ash", "ash@p.com", "url", NOW, 1300, "Gold", 500);
        assertThat(a).isNotEqualTo(b);
    }

    @Test
    @DisplayName("equals: different username")
    void equalsDifferentUsername() {
        PlayerProfileResponseDto a = new PlayerProfileResponseDto(
                ID, "ash", "ash@p.com", "url", NOW, 1200, "Gold", 500);
        PlayerProfileResponseDto b = new PlayerProfileResponseDto(
                ID, "misty", "ash@p.com", "url", NOW, 1200, "Gold", 500);
        assertThat(a).isNotEqualTo(b);
    }

    @Test
    @DisplayName("equals: null")
    void equalsNull() {
        PlayerProfileResponseDto a = new PlayerProfileResponseDto(
                ID, "ash", "ash@p.com", "url", NOW, 1200, "Gold", 500);
        assertThat(a).isNotEqualTo(null);
    }

    @Test
    @DisplayName("hashCode: consistent")
    void hashCodeConsistent() {
        PlayerProfileResponseDto a = new PlayerProfileResponseDto(
                ID, "ash", "ash@p.com", "url", NOW, 1200, "Gold", 500);
        PlayerProfileResponseDto b = new PlayerProfileResponseDto(
                ID, "ash", "ash@p.com", "url", NOW, 1200, "Gold", 500);
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
    }

    @Test
    @DisplayName("toString: contains username")
    void toStringContainsUsername() {
        PlayerProfileResponseDto dto = new PlayerProfileResponseDto(
                ID, "ash", "ash@p.com", "url", NOW, 1200, "Gold", 500);
        assertThat(dto.toString()).contains("ash");
    }
}
