package ar.edu.utn.frc.tup.piii.dtos.auth;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("RegisterRequestDto")
class RegisterRequestDtoTest {

    @Test
    @DisplayName("no-args constructor + setters")
    void noArgsAndSetters() {
        RegisterRequestDto dto = new RegisterRequestDto();
        dto.setUsername("ash");
        dto.setPassword("pikachu");
        dto.setEmail("ash@pokemon.com");
        assertThat(dto.getUsername()).isEqualTo("ash");
        assertThat(dto.getPassword()).isEqualTo("pikachu");
        assertThat(dto.getEmail()).isEqualTo("ash@pokemon.com");
    }

    @Test
    @DisplayName("all-args constructor")
    void allArgsConstructor() {
        RegisterRequestDto dto = new RegisterRequestDto("ash", "pikachu", "ash@pokemon.com");
        assertThat(dto.getUsername()).isEqualTo("ash");
        assertThat(dto.getPassword()).isEqualTo("pikachu");
        assertThat(dto.getEmail()).isEqualTo("ash@pokemon.com");
    }

    @Test
    @DisplayName("equals: reflexive")
    void equalsReflexive() {
        RegisterRequestDto dto = new RegisterRequestDto("a", "b", "c@c.com");
        assertThat(dto).isEqualTo(dto);
    }

    @Test
    @DisplayName("equals: null")
    void equalsNull() {
        assertThat(new RegisterRequestDto("a", "b", "c@c.com")).isNotEqualTo(null);
    }

    @Test
    @DisplayName("equals: different type")
    void equalsDifferentType() {
        assertThat(new RegisterRequestDto("a", "b", "c@c.com")).isNotEqualTo(42);
    }

    @Test
    @DisplayName("equals: equal objects")
    void equalsEqual() {
        RegisterRequestDto a = new RegisterRequestDto("ash", "pikachu", "ash@p.com");
        RegisterRequestDto b = new RegisterRequestDto("ash", "pikachu", "ash@p.com");
        assertThat(a).isEqualTo(b);
    }

    @Test
    @DisplayName("equals: different username")
    void equalsDifferentUsername() {
        assertThat(new RegisterRequestDto("ash", "p", "e@e.com"))
                .isNotEqualTo(new RegisterRequestDto("misty", "p", "e@e.com"));
    }

    @Test
    @DisplayName("equals: different password")
    void equalsDifferentPassword() {
        assertThat(new RegisterRequestDto("ash", "p1", "e@e.com"))
                .isNotEqualTo(new RegisterRequestDto("ash", "p2", "e@e.com"));
    }

    @Test
    @DisplayName("equals: different email")
    void equalsDifferentEmail() {
        assertThat(new RegisterRequestDto("ash", "p", "a@a.com"))
                .isNotEqualTo(new RegisterRequestDto("ash", "p", "b@b.com"));
    }

    @Test
    @DisplayName("equals: null username handled")
    void equalsNullUsername() {
        RegisterRequestDto a = new RegisterRequestDto(null, "p", "e@e.com");
        RegisterRequestDto b = new RegisterRequestDto(null, "p", "e@e.com");
        assertThat(a).isEqualTo(b);
        assertThat(a).isNotEqualTo(new RegisterRequestDto("ash", "p", "e@e.com"));
    }

    @Test
    @DisplayName("equals: null password handled")
    void equalsNullPassword() {
        RegisterRequestDto a = new RegisterRequestDto("ash", null, "e@e.com");
        RegisterRequestDto b = new RegisterRequestDto("ash", null, "e@e.com");
        assertThat(a).isEqualTo(b);
        assertThat(a).isNotEqualTo(new RegisterRequestDto("ash", "p", "e@e.com"));
    }

    @Test
    @DisplayName("equals: null email handled")
    void equalsNullEmail() {
        RegisterRequestDto a = new RegisterRequestDto("ash", "p", null);
        RegisterRequestDto b = new RegisterRequestDto("ash", "p", null);
        assertThat(a).isEqualTo(b);
        assertThat(a).isNotEqualTo(new RegisterRequestDto("ash", "p", "e@e.com"));
    }

    @Test
    @DisplayName("hashCode: consistent for equal objects")
    void hashCodeConsistent() {
        RegisterRequestDto a = new RegisterRequestDto("ash", "p", "e@e.com");
        RegisterRequestDto b = new RegisterRequestDto("ash", "p", "e@e.com");
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
    }

    @Test
    @DisplayName("toString: contains field values")
    void toStringContainsFields() {
        String str = new RegisterRequestDto("ash", "pikachu", "ash@p.com").toString();
        assertThat(str).contains("ash").contains("pikachu").contains("ash@p.com");
    }
}
