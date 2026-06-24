package ar.edu.utn.frc.tup.piii.dtos.auth;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponseDto {

    private UUID id;
    private String token;
    private String username;
    private String email;
    private String avatarUrl;
    private boolean firstLogin;
    private int elo;
    private String rankName;
    private int credits;
}
