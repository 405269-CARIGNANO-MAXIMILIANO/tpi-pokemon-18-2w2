package ar.edu.utn.frc.tup.piii.dtos.auth;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response DTO returned upon successful authentication or registration.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponseDto {

    /**
     * The JWT Bearer token.
     */
    private String token;

    /**
     * The authenticated player's username.
     */
    private String username;

    /**
     * Whether this is the player's first login. Used to trigger welcome pack delivery.
     */
    private boolean firstLogin;
}
