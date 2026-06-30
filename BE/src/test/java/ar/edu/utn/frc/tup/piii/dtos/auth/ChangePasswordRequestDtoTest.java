package ar.edu.utn.frc.tup.piii.dtos.auth;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("ChangePasswordRequestDto")
class ChangePasswordRequestDtoTest {

    // ── no-args constructor + setters ─────────────────────────────────────────

    @Test
    @DisplayName("no-args constructor produces empty object; setters work")
    void noArgsAndSetters() {
        ChangePasswordRequestDto dto = new ChangePasswordRequestDto();
        dto.setCurrentPassword("old");
        dto.setNewPassword("newPass");

        assertThat(dto.getCurrentPassword()).isEqualTo("old");
        assertThat(dto.getNewPassword()).isEqualTo("newPass");
    }

    // ── all-args constructor ──────────────────────────────────────────────────

    @Test
    @DisplayName("all-args constructor sets both fields")
    void allArgsConstructor() {
        ChangePasswordRequestDto dto = new ChangePasswordRequestDto("current", "newPass123");
        assertThat(dto.getCurrentPassword()).isEqualTo("current");
        assertThat(dto.getNewPassword()).isEqualTo("newPass123");
    }

    // ── equals ────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("equals: reflexive")
    void equalsReflexive() {
        ChangePasswordRequestDto dto = new ChangePasswordRequestDto("a", "b");
        assertThat(dto).isEqualTo(dto);
    }

    @Test
    @DisplayName("equals: null returns false")
    void equalsNull() {
        ChangePasswordRequestDto dto = new ChangePasswordRequestDto("a", "b");
        assertThat(dto).isNotEqualTo(null);
    }

    @Test
    @DisplayName("equals: different type returns false")
    void equalsDifferentType() {
        ChangePasswordRequestDto dto = new ChangePasswordRequestDto("a", "b");
        assertThat(dto).isNotEqualTo("string");
    }

    @Test
    @DisplayName("equals: same field values returns true")
    void equalsSymmetric() {
        ChangePasswordRequestDto a = new ChangePasswordRequestDto("old", "new");
        ChangePasswordRequestDto b = new ChangePasswordRequestDto("old", "new");
        assertThat(a).isEqualTo(b);
    }

    @Test
    @DisplayName("equals: different currentPassword returns false")
    void equalsDifferentCurrentPassword() {
        ChangePasswordRequestDto a = new ChangePasswordRequestDto("old1", "new");
        ChangePasswordRequestDto b = new ChangePasswordRequestDto("old2", "new");
        assertThat(a).isNotEqualTo(b);
    }

    @Test
    @DisplayName("equals: different newPassword returns false")
    void equalsDifferentNewPassword() {
        ChangePasswordRequestDto a = new ChangePasswordRequestDto("old", "new1");
        ChangePasswordRequestDto b = new ChangePasswordRequestDto("old", "new2");
        assertThat(a).isNotEqualTo(b);
    }

    @Test
    @DisplayName("equals: null currentPassword field handled")
    void equalsNullCurrentPassword() {
        ChangePasswordRequestDto a = new ChangePasswordRequestDto(null, "new");
        ChangePasswordRequestDto b = new ChangePasswordRequestDto(null, "new");
        assertThat(a).isEqualTo(b);

        ChangePasswordRequestDto c = new ChangePasswordRequestDto("old", "new");
        assertThat(a).isNotEqualTo(c);
    }

    @Test
    @DisplayName("equals: null newPassword field handled")
    void equalsNullNewPassword() {
        ChangePasswordRequestDto a = new ChangePasswordRequestDto("old", null);
        ChangePasswordRequestDto b = new ChangePasswordRequestDto("old", null);
        assertThat(a).isEqualTo(b);

        ChangePasswordRequestDto c = new ChangePasswordRequestDto("old", "new");
        assertThat(a).isNotEqualTo(c);
    }

    // ── hashCode ──────────────────────────────────────────────────────────────

    @Test
    @DisplayName("hashCode: equal objects have equal hashCode")
    void hashCodeConsistent() {
        ChangePasswordRequestDto a = new ChangePasswordRequestDto("old", "new");
        ChangePasswordRequestDto b = new ChangePasswordRequestDto("old", "new");
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
    }

    // ── toString ──────────────────────────────────────────────────────────────

    @Test
    @DisplayName("toString: contains field values")
    void toStringContainsFields() {
        ChangePasswordRequestDto dto = new ChangePasswordRequestDto("old", "new");
        String str = dto.toString();
        assertThat(str).contains("old").contains("new");
    }
}
