package ar.edu.utn.frc.tup.piii.dtos.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for changing a player's password.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChangePasswordRequestDto {

    /**
     * The player's current password for verification.
     */
    @NotBlank
    private String currentPassword;

    /**
     * The new password to set. Must be at least 6 characters.
     */
    @NotBlank
    @Size(min = 6)
    private String newPassword;
}
