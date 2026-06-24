package ar.edu.utn.frc.tup.piii.dtos.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdatePlayerRequestDto(
        @NotBlank @Size(min = 3, max = 30) String username,
        @NotBlank @Email String email,
        String avatarUrl
) {}
