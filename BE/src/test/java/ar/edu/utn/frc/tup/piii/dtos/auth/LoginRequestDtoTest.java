package ar.edu.utn.frc.tup.piii.dtos.auth;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("LoginRequestDto")
class LoginRequestDtoTest {

    @Test
    @DisplayName("no-args constructor + setters")
    void noArgsAndSetters() {
        LoginRequestDto dto = new LoginRequestDto();
        dto.setIdentifier("user@test.com");
        dto.setPassword("pass");
        assertThat(dto.getIdentifier()).isEqualTo("user@test.com");
        assertThat(dto.getPassword()).isEqualTo("pass");
    }

    @Test
    @DisplayName("all-args constructor")
    void allArgsConstructor() {
        LoginRequestDto dto = new LoginRequestDto("user", "secret");
        assertThat(dto.getIdentifier()).isEqualTo("user");
        assertThat(dto.getPassword()).isEqualTo("secret");
    }

    @Test
    @DisplayName("equals: reflexive")
    void equalsReflexive() {
        LoginRequestDto dto = new LoginRequestDto("user", "pass");
        assertThat(dto).isEqualTo(dto);
    }

    @Test
    @DisplayName("equals: null returns false")
    void equalsNull() {
        assertThat(new LoginRequestDto("u", "p")).isNotEqualTo(null);
    }

    @Test
    @DisplayName("equals: different type")
    void equalsDifferentType() {
        assertThat(new LoginRequestDto("u", "p")).isNotEqualTo("string");
    }

    @Test
    @DisplayName("equals: equal objects")
    void equalsEqual() {
        assertThat(new LoginRequestDto("u", "p")).isEqualTo(new LoginRequestDto("u", "p"));
    }

    @Test
    @DisplayName("equals: different identifier")
    void equalsDifferentIdentifier() {
        assertThat(new LoginRequestDto("u1", "p")).isNotEqualTo(new LoginRequestDto("u2", "p"));
    }

    @Test
    @DisplayName("equals: different password")
    void equalsDifferentPassword() {
        assertThat(new LoginRequestDto("u", "p1")).isNotEqualTo(new LoginRequestDto("u", "p2"));
    }

    @Test
    @DisplayName("equals: null identifier handled")
    void equalsNullIdentifier() {
        LoginRequestDto a = new LoginRequestDto(null, "p");
        LoginRequestDto b = new LoginRequestDto(null, "p");
        assertThat(a).isEqualTo(b);
        assertThat(a).isNotEqualTo(new LoginRequestDto("u", "p"));
    }

    @Test
    @DisplayName("equals: null password handled")
    void equalsNullPassword() {
        LoginRequestDto a = new LoginRequestDto("u", null);
        LoginRequestDto b = new LoginRequestDto("u", null);
        assertThat(a).isEqualTo(b);
        assertThat(a).isNotEqualTo(new LoginRequestDto("u", "p"));
    }

    @Test
    @DisplayName("hashCode: consistent for equal objects")
    void hashCodeConsistent() {
        assertThat(new LoginRequestDto("u", "p").hashCode())
                .isEqualTo(new LoginRequestDto("u", "p").hashCode());
    }

    @Test
    @DisplayName("toString: contains field values")
    void toStringContainsFields() {
        String str = new LoginRequestDto("myUser", "myPass").toString();
        assertThat(str).contains("myUser").contains("myPass");
    }
}
