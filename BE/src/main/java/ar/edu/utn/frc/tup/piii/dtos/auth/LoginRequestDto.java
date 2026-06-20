package ar.edu.utn.frc.tup.piii.dtos.auth;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for player authentication.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginRequestDto {

    /**
     * The player's username or email address.
     */
    @NotBlank
    private String identifier;

    /**
     * The player's password.
     */
    @NotBlank
    private String password;
}
